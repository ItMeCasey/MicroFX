package com.itmecasey.microfx.core.effect;

import com.itmecasey.microfx.core.config.MicroFxConfig;
import com.itmecasey.microfx.core.pool.Kind;
import com.itmecasey.microfx.core.pool.Priority;
import com.itmecasey.microfx.script.ScriptState;

/**
 * Foam where surface water meets a solid block, and mist at the foot of waterfalls. One scan of the area around the
 * camera, a slice per tick, finds both; the places found then shed small particles at random.
 */
public final class FoamEffect implements ClientMicroEffect {
    static final int CAPACITY = 4096;
    /** Flecks a seam sheds in a tick. */
    private static final float FOAM_RATE = 0.6f;
    /** The side number that marks the foot of a fall instead of a seam. */
    private static final int FALL = 4;
    private static final int VERTICAL = 16;
    private static final int[] DX = {1, -1, 0, 0};
    private static final int[] DZ = {0, 0, 1, -1};

    private final FxEngine engine;
    private final MicroFxConfig.Foam config;
    private final MicroFxConfig.Module mist;
    private final WaterView world;

    private Seams ready;
    private Seams scanning;
    /** Columns around the camera, nearest first, so that a full list drops the farthest seams. */
    private int[] offsetX = new int[0], offsetZ = new int[0];
    private int offsetRadius = -1;
    private int centerX, centerY, centerZ, radius, column;

    public FoamEffect(FxEngine engine, MicroFxConfig.Foam config, MicroFxConfig.Module mist, WaterView world) {
        this(engine, config, mist, world, CAPACITY);
    }

    public FoamEffect(FxEngine engine, MicroFxConfig.Foam config, MicroFxConfig.Module mist, WaterView world,
                      int capacity) {
        this.mist = mist;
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
        if (!config.enabled() && !mist.enabled()) {
            reset();
            return;
        }
        scan();
        emit();
    }

    private void scan() {
        if (column == 0) {
            centerX = (int) Math.floor(engine.culler.cameraX());
            centerY = (int) Math.floor(engine.culler.cameraY());
            centerZ = (int) Math.floor(engine.culler.cameraZ());
            radius = (int) Math.max(config.maxDistance(), mist.maxDistance());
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
                if (mist.enabled() && world.isFallBase(x, y, z)) {
                    scanning.add(x, y, z, FALL);
                }
                if (!config.enabled() || !world.isSurfaceWater(x, y, z)) {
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

    private void emit() {
        Seams seams = ready;
        // At most half of what is left, so sparks and dust always have room.
        int share = (engine.remaining() + 1) / 2;
        // On big water every shore gets sparser foam, so the far ones are not starved. A fleck lives about 27 ticks.
        double rate = Math.min(FOAM_RATE * config.density(),
                Math.min(share, config.particleCount() / 27.0) / Math.max(1, seams.count));
        for (int i = 0; i < seams.count && share > 0; i++) {
            int side = seams.side[i];
            if (side == FALL) {
                share -= spray(seams.x[i], seams.y[i], seams.z[i], share);
                continue;
            }
            if (!config.enabled()) {
                continue;
            }
            for (int n = engine.count(rate); n > 0 && share > 0; n--) {
                // Anywhere along the edge, just on the water side of it.
                double along = engine.random() - 0.5;
                double px = seams.x[i] + 0.5 + DX[side] * 0.47 + DZ[side] * along;
                double pz = seams.z[i] + 0.5 + DZ[side] * 0.47 + DX[side] * along;
                double py = seams.y[i] + 0.005 + engine.random() * 0.004;
                if (!engine.culler.visible(px, py, pz, config.maxDistance())) {
                    break;
                }
                if (!ScriptState.allow("water_foam", px, py, pz)) {
                    continue;
                }
                int alpha = 150 + (int) (engine.random() * 90);
                share--;
                engine.spawn(config, Priority.FOAM, Kind.FOAM, px, py, pz,
                        -DX[side], 0.08f + engine.random() * 0.22f, -DZ[side],
                        alpha << 24 | 0xF4FBFF, 16 + (int) (engine.random() * 22));
            }
        }
    }

    private int spray(int x, double y, int z, int share) {
        if (!mist.enabled() || engine.pool.live(Kind.MIST) >= mist.particleCount() || !engine.culler.visible(x + 0.5, y, z + 0.5, mist.maxDistance())
                || !ScriptState.allow("waterfall_mist", x + 0.5, y, z + 0.5)) {
            return 0;
        }
        int used = Math.min(share, engine.count(4 * mist.density()));
        for (int i = 0; i < used; i++) {
            float dx = engine.random() - 0.5f, dz = engine.random() - 0.5f;
            engine.spawn(mist, Priority.FOAM, Kind.MIST, x + 0.5 + dx, y - 0.05 + engine.random() * 0.15, z + 0.5 + dz,
                    dx * 0.1f, 0.02f + engine.random() * 0.03f, dz * 0.1f, 0x80EAF4FF,
                    16 + (int) (engine.random() * 16));
        }
        return used;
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
