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
    private static final int VERTICAL = 8;
    private static final int[] DX = {1, -1, 0, 0};
    private static final int[] DZ = {0, 0, 1, -1};

    private final FxEngine engine;
    private final MicroFxConfig.Foam config;
    private final WaterView world;

    private Seams ready = new Seams();
    private Seams scanning = new Seams();
    private int centerX, centerY, centerZ, radius, column;

    public FoamEffect(FxEngine engine, MicroFxConfig.Foam config, WaterView world) {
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
        }
        int width = radius * 2 + 1;
        int columns = width * width;
        int slice = (columns + config.scanIntervalTicks() - 1) / config.scanIntervalTicks();
        for (int end = Math.min(columns, column + slice); column < end; column++) {
            scanColumn(centerX - radius + column % width, centerZ - radius + column / width);
        }
        if (column >= columns) {
            Seams done = scanning;
            scanning = ready;
            ready = done;
            column = 0;
        }
    }

    private void scanColumn(int x, int z) {
        double range = config.maxDistance();
        // A tall thin sphere around the column's scanned height; nothing behind the camera is read.
        if (!engine.culler.visible(x + 0.5, centerY, z + 0.5, range + VERTICAL, VERTICAL + 1)) {
            return;
        }
        for (int y = centerY - VERTICAL; y <= centerY + VERTICAL; y++) {
            if (!world.sectionMayHaveWater(x, y, z)) {
                y |= 15;
                continue;
            }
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

    private void emit(long gameTime) {
        Seams seams = ready;
        for (int i = 0; i < seams.count && engine.canSpawn(); i++) {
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
            engine.spawn(Priority.FOAM, Kind.FOAM, px, py, pz, -DX[side], 0, -DZ[side],
                    alpha << 24 | 0xF4FBFF, PERIOD);
        }
    }

    private static final class Seams {
        final int[] x = new int[CAPACITY];
        final int[] z = new int[CAPACITY];
        final double[] y = new double[CAPACITY];
        final byte[] side = new byte[CAPACITY];
        int count;

        void add(int bx, double surface, int bz, int face) {
            if (count < CAPACITY) {
                x[count] = bx;
                y[count] = surface;
                z[count] = bz;
                side[count] = (byte) face;
                count++;
            }
        }
    }
}
