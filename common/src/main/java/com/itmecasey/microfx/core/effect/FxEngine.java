package com.itmecasey.microfx.core.effect;

import com.itmecasey.microfx.core.config.MicroFxConfig;
import com.itmecasey.microfx.core.cull.Culler;
import com.itmecasey.microfx.core.cull.ViewTest;
import com.itmecasey.microfx.core.pool.ParticlePool;
import com.itmecasey.microfx.core.pool.Priority;
import com.itmecasey.microfx.core.pool.SpawnBudget;

/** The pool, the budget and the culling that every module shares. */
public final class FxEngine {
    /** Minecraft's own Particles setting. */
    public enum Detail {
        ALL, DECREASED, MINIMAL
    }

    public final ParticlePool pool = new ParticlePool(MicroFxConfig.MAX_LIVE_HARD_LIMIT);
    public final Culler culler;
    private final MicroFxConfig config;
    private final SpawnBudget budget = new SpawnBudget();
    private long seed = 0x2545F4914F6CDD1DL;
    private boolean active;
    private int turn;

    public FxEngine(MicroFxConfig config, ViewTest view) {
        this.config = config;
        this.culler = new Culler(view);
    }

    /** Starts a tick: applies the caps, ages the particles and then runs the modules, a different one first each time. */
    public void tick(Detail detail, long gameTime, ClientMicroEffect[] modules) {
        boolean wasActive = active;
        active = config.enabled() && detail != Detail.MINIMAL;
        if (!active) {
            if (wasActive) {
                pool.clear();
                budget.reset(0);
                for (ClientMicroEffect module : modules) {
                    module.reset();
                }
            }
            return;
        }
        int divisor = detail == Detail.DECREASED ? 2 : 1;
        pool.limit(config.maxLiveParticles() / divisor);
        budget.reset(config.maxSpawnsPerTick() / divisor);
        pool.tick();
        turn++;
        for (int i = 0; i < modules.length; i++) {
            modules[Math.floorMod(turn + i, modules.length)].tick(gameTime);
        }
    }

    public boolean active() {
        return active;
    }

    /** New particles still allowed this tick. */
    public int remaining() {
        return budget.remaining();
    }

    /** Adds one particle, sized and limited by its effect's settings. */
    public boolean spawn(MicroFxConfig.Module look, Priority priority, byte kind, double x, double y, double z,
                         float vx, float vy, float vz, int argb, int lifeTicks) {
        if (pool.live(kind) >= look.particleCount() || !budget.take()
                || !pool.add(priority, kind, x, y, z, vx, vy, vz, argb, lifeTicks)) {
            return false;
        }
        double low = Math.min(look.minSize(), look.maxSize()), high = Math.max(look.minSize(), look.maxSize());
        pool.styleNewest(priority, (float) (low + random() * (high - low)), (float) look.speed());
        return true;
    }

    /** A number from 0 (inclusive) to 1 (exclusive), without allocating. */
    public float random() {
        seed ^= seed << 13;
        seed ^= seed >>> 7;
        seed ^= seed << 17;
        return (seed >>> 40) * 0x1.0p-24f;
    }

    /** A base particle count scaled by a module's density, rounding the fraction up by chance. */
    public int count(double base) {
        int whole = (int) base;
        return random() < base - whole ? whole + 1 : whole;
    }

    public void clear() {
        pool.clear();
    }
}
