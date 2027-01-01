package com.itmecasey.microfx.core.effect;

import com.itmecasey.microfx.core.config.MicroFxConfig;
import com.itmecasey.microfx.core.pool.Kind;
import com.itmecasey.microfx.core.pool.Priority;

/**
 * Foam along the seam where surface water meets a solid block. The area around the camera is scanned a slice per tick;
 * the seams found are then replayed, each on its own beat.
 */
public final class FoamEffect implements ClientMicroEffect {
    public static final int PERIOD = 40;
    static final int CAPACITY = 4096;
    private static final int VERTICAL = 16;
    private static final int[] DX = {1, -1, 0, 0};
    private static final int[] DZ = {0, 0, 1, -1};

    private final FxEngine engine;
    private final MicroFxConfig.Foam config;
    private final WaterView world;

    private Seams ready;
    private Seams scanning;
    /** Columns around the camera, nearest first, so that a full list drops the farthest seams. */
    private int[] offsetX = new int[0], offsetZ = new int[0];
    private int offsetRadius = -1;
    private int centerX, centerY, centerZ, radius, column;

    public FoamEffect(FxEngine engine, MicroFxConfig.Foam config, WaterView world) {
        this(engine, config, world, CAPACITY);
    }

    public FoamEffect(FxEngine engine, MicroFxConfig.Foam config, WaterView world, int capacity) {
        this.ready = new Seams(capacity);
        this.scanning = new Seams(capacity);
        this.engine = engine;
        this.config = config;
        this.world = world;
        reset();
    }

    @Override
    public String id() {
        return "water_foam";
    }

    @Override
    public void reset() {
        ready.count = 0;
        scanning.count = 0;
        column = 0;
        radius = 0;
    }

    /** Squared horizontal distance of a found seam from the scan's center; for tests. */
    public int seamDistanceSquared(int index) {
        int dx = ready.x[index] - centerX, dz = ready.z[index] - centerZ;
        return dx * dx + dz * dz;
    }

    public int seams() {
        return ready.count;
    }

    @Override
    public void tick(long gameTime) {
        if (!config.enabled()) {
            reset();
            return;
        }
        scan();
        emit(gameTime);
    }

    private void scan() {
        if (column == 0) {
            centerX = (int) Math.floor(engine.culler.cameraX());
            centerY = (int) Math.floor(engine.culler.cameraY());
            centerZ = (int) Math.floor(engine.culler.cameraZ());
            radius = (int) config.maxDistance();
            scanning.count = 0;
            order(radius);
        }
        int columns = offsetX.length;
        int slice = (columns + config.scanIntervalTicks() - 1) / config.scanIntervalTicks();
        for (int end = Math.min(columns, column + slice); column < end; column++) {
            scanColumn(centerX + offsetX[column], centerZ + offsetZ[column]);
        }
        if (column >= columns) {
            Seams done = scanning;
            scanning = ready;
            ready = done;
            column = 0;
        }
    }

    /** Rebuilds the column order, only when the radius changes. */
    private void order(int range) {
        if (range == offsetRadius) {
            return;
        }
        offsetRadius = range;
        int[] start = new int[range * range + 2];
        for (int x = -range; x <= range; x++) {
            for (int z = -range; z <= range; z++) {
                if (x * x + z * z <= range * range) {
                    start[x * x + z * z + 1]++;
                }
            }
        }
        for (int i = 1; i < start.length; i++) {
            start[i] += start[i - 1];
        }
        offsetX = new int[start[start.length - 1]];
        offsetZ = new int[offsetX.length];
        for (int x = -range; x <= range; x++) {
            for (int z = -range; z <= range; z++) {
                if (x * x + z * z <= range * range) {
                    int at = start[x * x + z * z]++;
                    offsetX[at] = x;
                    offsetZ[at] = z;
                }
            }
        }
    }

    private void scanColumn(int x, int z) {
        // Not tested against the view: a shore behind the camera is ready when the player turns.
        int top = centerY + VERTICAL;
        for (int from = centerY - VERTICAL; from <= top; from = (from | 15) + 1) {
            if (!world.sectionMayHaveWater(x, from, z)) {
                continue;
            }
            for (int y = from, end = Math.min(top, from | 15); y <= end; y++) {
                if (!world.isSurfaceWater(x, y, z)) {
                    continue;
                }
                for (int side = 0; side < DX.length; side++) {
                    if (world.isSolid(x + DX[side], y, z + DZ[side])) {
                        scanning.add(x, y + world.surfaceHeight(x, y, z), z, side);
                    }
                }
            }
        }
    }

    private void emit(long gameTime) {
        Seams seams = ready;
        // At most half of what is left, so sparks and dust always have room and the pool never evicts live foam.
        int share = (engine.remaining() + 1) / 2;
        for (int i = 0; i < seams.count && share > 0; i++) {
            int hash = (seams.x[i] * 31 + seams.z[i]) * 31 + seams.side[i];
            if (Math.floorMod(gameTime + hash, (long) PERIOD) != 0) {
                continue;
            }
            // On the water side of the seam, pointing away from the solid block.
            int side = seams.side[i];
            double px = seams.x[i] + 0.5 + DX[side] * 0.47;
            double pz = seams.z[i] + 0.5 + DZ[side] * 0.47;
            double py = seams.y[i] + 0.005;
            if (!engine.culler.visible(px, py, pz, config.maxDistance())
                    || engine.random() >= config.intensity()) {
                continue;
            }
            int alpha = (int) Math.min(255, 210 * Math.max(1, config.intensity()));
            share--;
            engine.spawn(Priority.FOAM, Kind.FOAM, px, py, pz, -DX[side], 0, -DZ[side],
                    alpha << 24 | 0xF4FBFF, PERIOD);
        }
    }

    private static final class Seams {
        final int[] x, z;
        final double[] y;
        final byte[] side;
        int count;

        Seams(int capacity) {
            x = new int[capacity];
            z = new int[capacity];
            y = new double[capacity];
            side = new byte[capacity];
        }

        void add(int bx, double surface, int bz, int face) {
            if (count < x.length) {
                x[count] = bx;
                y[count] = surface;
                z[count] = bz;
                side[count] = (byte) face;
                count++;
            }
        }
    }
}
