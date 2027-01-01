package com.itmecasey.microfx.neoforge.client;

import com.itmecasey.barelycore.api.config.BarelyCoreConfigs;
import com.itmecasey.microfx.ModInfo;
import com.itmecasey.microfx.core.config.MicroFxConfig;

import java.util.function.Supplier;

/** The settings, stored by the loader's own config system through Barely Core. */
final class NativeConfig implements MicroFxConfig {
    private final Supplier<Boolean> enabled;
    private final Supplier<Integer> maxLive, maxSpawns;
    private final Dust dust;
    private final Sparks sparks;
    private final Foam foam;
    private final Debris debris;
    private final Module cave, mist;

    NativeConfig() {
        var b = BarelyCoreConfigs.builder(ModInfo.ID, BarelyCoreConfigs.Side.CLIENT, ModInfo.ID + "-client.toml");
        enabled = b.comment("Turns every effect on or off.").define("enabled", true);
        maxLive = b.comment("Most micro-particles alive at once.").define("maxLiveParticles", 800, 0, MAX_LIVE_HARD_LIMIT);
        maxSpawns = b.comment("Most new micro-particles per tick.").define("maxSpawnsPerTick", 32, 0, 256);

        b.push("ground_dust");
        Shared d = new Shared(b, 28);
        Supplier<Double> deceleration = b.comment("How sharp a slowdown raises dust, in blocks per tick.")
                .define("minDeceleration", 0.08, 0.01, 1.0);
        b.pop();

        b.push("redstone_sparks");
        Shared s = new Shared(b, 28);
        Supplier<Integer> window = b.comment("Two switches within this many ticks make sparks.")
                .define("minToggleWindowTicks", 6, 1, 40);
        b.pop();

        b.push("water_foam");
        Shared f = new Shared(b, 48);
        Supplier<Integer> interval = b.comment("Ticks taken to scan the area around you once.")
                .define("scanIntervalTicks", 10, 2, 100);
        b.pop();

        b.push("directional_debris");
        Shared x = new Shared(b, 28);
        Supplier<Double> bias = b.comment("How strongly break chips fly away from you.")
                .define("velocityBias", 0.65, 0.0, 1.0);
        b.pop();

        b.push("cave_dust");
        cave = new Shared(b, 16);
        b.pop();

        b.push("waterfall_mist");
        mist = new Shared(b, 48);
        b.pop();
        b.register();

        class DustValues extends Shared implements Dust {
            DustValues() { super(d); }
            public double minDeceleration() { return deceleration.get(); }
        }
        class SparkValues extends Shared implements Sparks {
            SparkValues() { super(s); }
            public int minToggleWindowTicks() { return window.get(); }
        }
        class FoamValues extends Shared implements Foam {
            FoamValues() { super(f); }
            public int scanIntervalTicks() { return interval.get(); }
        }
        class DebrisValues extends Shared implements Debris {
            DebrisValues() { super(x); }
            public double velocityBias() { return bias.get(); }
        }
        dust = new DustValues();
        sparks = new SparkValues();
        foam = new FoamValues();
        debris = new DebrisValues();
    }

    public boolean enabled() { return enabled.get(); }
    public int maxLiveParticles() { return maxLive.get(); }
    public int maxSpawnsPerTick() { return maxSpawns.get(); }
    public Dust groundDust() { return dust; }
    public Sparks redstoneSparks() { return sparks; }
    public Foam waterFoam() { return foam; }
    public Debris directionalDebris() { return debris; }
    public Module caveDust() { return cave; }
    public Module waterfallMist() { return mist; }

    /** The settings every module has. */
    private static class Shared implements Module {
        private final Supplier<Boolean> on;
        private final Supplier<Integer> distance;
        private final Supplier<Double> strength;

        Shared(BarelyCoreConfigs.Builder b, int range) {
            on = b.define("enabled", true);
            distance = b.comment("Blocks from the camera.").define("maxDistance", range, 4, range);
            strength = b.comment("How much of the effect.").define("intensity", 1.0, 0.0, 2.0);
        }

        Shared(Shared other) {
            on = other.on;
            distance = other.distance;
            strength = other.strength;
        }

        public boolean enabled() { return on.get(); }
        public double maxDistance() { return distance.get(); }
        public double intensity() { return strength.get(); }
    }
}
