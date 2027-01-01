package com.itmecasey.microfx.core.effect;

import com.itmecasey.microfx.core.config.MicroFxConfig;
import com.itmecasey.microfx.core.pool.Kind;
import com.itmecasey.microfx.core.pool.Priority;

import java.util.Arrays;
import java.util.function.IntSupplier;

/** Skid puffs when something on the ground slows down sharply. */
public final class DustEffect implements ClientMicroEffect {
    private static final int SLOTS = 2048;
    private static final int HISTORY = 3;
    private static final int COOLDOWN = 5;
    /** Movement faster than this in one tick is a teleport. */
    private static final double TELEPORT = 4.0;

    private final FxEngine engine;
    private final MicroFxConfig.Dust config;
    private final int[] ids = new int[SLOTS];
    private final long[] seen = new long[SLOTS];
    private final long[] quietUntil = new long[SLOTS];
    private final float[] vx = new float[SLOTS * HISTORY];
    private final float[] vz = new float[SLOTS * HISTORY];
    private final boolean[] airborne = new boolean[SLOTS];
    private final float[] fall = new float[SLOTS];

    public DustEffect(FxEngine engine, MicroFxConfig.Dust config) {
        this.engine = engine;
        this.config = config;
        reset();
    }

    @Override
    public String id() {
        return "ground_dust";
    }

    @Override
    public void reset() {
        Arrays.fill(seen, Long.MIN_VALUE / 2);
    }

    /**
     * What one entity did in the last tick. Call only for entities worth drawing; one that was not observed on the
     * previous tick starts over.
     *
     * @param dx,dy,dz how far it moved
     * @param landings whether coming down from a fall puffs too
     * @param color    the ground's color, asked only when there is a puff
     */
    public void observe(int entity, long gameTime, double x, double y, double z, double dx, double dy, double dz,
                        boolean grounded, boolean landings, IntSupplier ground) {
        int slot = entity & (SLOTS - 1);
        int base = slot * HISTORY;
        if (ids[slot] != entity || gameTime - seen[slot] != 1) {
            ids[slot] = entity;
            Arrays.fill(vx, base, base + HISTORY, 0);
            Arrays.fill(vz, base, base + HISTORY, 0);
            quietUntil[slot] = 0;
            airborne[slot] = false;
            fall[slot] = 0;
        }
        seen[slot] = gameTime;

        double speed = Math.sqrt(dx * dx + dz * dz);
        if (speed > TELEPORT || Math.abs(dy) > TELEPORT) {
            Arrays.fill(vx, base, base + HISTORY, 0);
            Arrays.fill(vz, base, base + HISTORY, 0);
            return;
        }
        // The fastest of the last few ticks: other players' mobs stop over several ticks on a client.
        double best = 0;
        float bestX = 0, bestZ = 0;
        for (int i = base; i < base + HISTORY; i++) {
            double s = Math.sqrt(vx[i] * vx[i] + vz[i] * vz[i]);
            if (s > best) {
                best = s;
                bestX = vx[i];
                bestZ = vz[i];
            }
        }
        int write = base + (int) Math.floorMod(gameTime, (long) HISTORY);
        vx[write] = (float) dx;
        vz[write] = (float) dz;

        boolean landed = landings && grounded && airborne[slot] && fall[slot] > 0.35f;
        airborne[slot] = !grounded;
        fall[slot] = grounded ? 0 : (float) Math.max(0, -dy);

        boolean skid = grounded && best - speed >= config.minDeceleration();
        if (!(skid || landed) || gameTime < quietUntil[slot]
                || !engine.culler.visible(x, y, z, config.maxDistance())) {
            return;
        }
        quietUntil[slot] = gameTime + COOLDOWN;
        int color = ground.getAsInt();
        int puffs = engine.count((landed ? 4 : 2) * config.intensity());
        for (int i = 0; i < puffs; i++) {
            float sx = (engine.random() - 0.5f) * 0.04f;
            float sz = (engine.random() - 0.5f) * 0.04f;
            if (skid) {
                sx -= (float) (bestX / best) * 0.05f;
                sz -= (float) (bestZ / best) * 0.05f;
            }
            engine.spawn(Priority.DUST, Kind.DUST,
                    x + (engine.random() - 0.5f) * 0.35, y + 0.04, z + (engine.random() - 0.5f) * 0.35,
                    sx, 0.012f + engine.random() * 0.015f, sz, color, 10 + (int) (engine.random() * 6));
        }
    }
}
