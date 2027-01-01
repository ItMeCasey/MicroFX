package com.itmecasey.microfx.neoforge.client;

import com.itmecasey.barelycore.api.config.BarelyCoreConfigs;
import com.itmecasey.microfx.ModInfo;
import com.itmecasey.microfx.core.aura.AuraStyle;
import com.itmecasey.microfx.core.config.MicroFxConfig;
import com.itmecasey.microfx.script.ScriptState;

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
    private final Supplier<Boolean> auraOn;
    private final Module[] auras = new Module[AuraStyle.values().length];

    NativeConfig() {
        var b = BarelyCoreConfigs.builder(ModInfo.ID, BarelyCoreConfigs.Side.CLIENT, ModInfo.ID + "-client.toml");
        enabled = key(b, "enabled").define("enabled", true);
        maxLive = key(b, "maxLiveParticles").define("maxLiveParticles", 3000, 0, MAX_LIVE_HARD_LIMIT);
        maxSpawns = key(b, "maxSpawnsPerTick").define("maxSpawnsPerTick", 160, 0, 200);

        b.push("ground_dust");
        Shared d = new Shared(b, 28, 100, 10, 50, 4, 7);
        Supplier<Double> deceleration = key(b, "minDeceleration").define("minDeceleration", 0.08, 0.01, 1.0);
        b.pop();

        b.push("redstone_sparks");
        Shared s = new Shared(b, 28, 40, 10, 100, 3, 5);
        Supplier<Integer> window = key(b, "minToggleWindowTicks").define("minToggleWindowTicks", 6, 1, 40);
        b.pop();

        b.push("water_foam");
        Shared f = new Shared(b, 48, 150, 10, 65, 3, 7);
        Supplier<Integer> interval = key(b, "scanIntervalTicks").define("scanIntervalTicks", 10, 2, 100);
        b.pop();

        b.push("directional_debris");
        // Its count is chips per block, not tens alive.
        Shared x = new Shared(b, 28, 32, 1, 90, 10, 19);
        Supplier<Double> bias = key(b, "velocityBias").define("velocityBias", 0.65, 0.0, 1.0);
        b.pop();

        b.push("cave_dust");
        cave = new Shared(b, 16, 140, 10, 129, 2, 5);
        b.pop();

        b.push("waterfall_mist");
        mist = new Shared(b, 48, 60, 10, 100, 5, 8);
        b.pop();
        b.push("items");
        auraOn = key(b, "itemEffects").define("enabled", true);
        b.pop();
        for (AuraStyle style : AuraStyle.values()) {
            b.push(style.key());
            auras[style.ordinal()] = new Shared(b, style);
            b.pop();
        }
        b.register();
        d.name = "ground_dust";
        s.name = "redstone_sparks";
        f.name = "water_foam";
        x.name = "directional_debris";
        ((Shared) cave).name = "cave_dust";
        ((Shared) mist).name = "waterfall_mist";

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

    /** Names the label's translation; whole numbers with a range of 200 or less show as sliders. */
    private static BarelyCoreConfigs.Builder key(BarelyCoreConfigs.Builder b, String name) {
        return b.translation(ModInfo.ID + ".config." + name);
    }

    public boolean enabled() { return enabled.get(); }

    /** The player's own switch for an effect, before any script. */
    boolean configured(String effect) {
        Module[] all = {dust, sparks, foam, debris, cave, mist};
        for (Module module : all) {
            if (effect.equals(((Shared) module).name)) {
                return ((Shared) module).on.get();
            }
        }
        return "item_effects".equals(effect) && auraOn.get();
    }
    public int maxLiveParticles() { return maxLive.get(); }
    public int maxSpawnsPerTick() { return maxSpawns.get(); }
    public Dust groundDust() { return dust; }
    public Sparks redstoneSparks() { return sparks; }
    public Foam waterFoam() { return foam; }
    public Debris directionalDebris() { return debris; }
    public Module caveDust() { return cave; }
    public Module waterfallMist() { return mist; }
    public boolean itemEffects() { return ScriptState.enabled("item_effects", auraOn.get()); }
    public Module itemAura(AuraStyle style) { return auras[style.ordinal()]; }

    /** The settings every effect has. Sizes are stored in tenths of a pixel so that they are sliders. */
    private static class Shared implements Module {
        private final Supplier<Boolean> on;
        private final Supplier<Integer> distance, count, thickness, pace, smallest, largest;
        private final int countStep;
        /** The effect's name to scripts; none for one item effect, which keeps the player's own switch. */
        String name;

        Shared(BarelyCoreConfigs.Builder b, int range, int number, int step, int thick, int small, int large) {
            countStep = step;
            on = key(b, "enabled").define("enabled", true);
            count = key(b, step == 1 ? "chipCount" : "particleCount").define("particleCount", number, 0, 200);
            thickness = key(b, "density").define("density", thick, 0, 200);
            pace = key(b, "speed").define("speed", 100, 10, 200);
            smallest = key(b, "minSize").define("minSize", small, 1, 40);
            largest = key(b, "maxSize").define("maxSize", large, 1, 40);
            distance = key(b, "maxDistance").define("maxDistance", range, 4, range);
        }

        Shared(BarelyCoreConfigs.Builder b, AuraStyle style) {
            countStep = 1;
            on = key(b, "enabled").define("enabled", true);
            count = key(b, "itemCount").define("particleCount", style.count, 0, 100);
            thickness = key(b, "tightness").define("density", 100, 0, 200);
            pace = key(b, "speed").define("speed", 100, 10, 200);
            smallest = key(b, "minSize").define("minSize", style.minTenths, 1, 40);
            largest = key(b, "maxSize").define("maxSize", style.maxTenths, 1, 40);
            distance = key(b, "maxDistance").define("maxDistance", 24, 4, 48);
        }

        Shared(Shared other) {
            on = other.on;
            distance = other.distance;
            count = other.count;
            thickness = other.thickness;
            pace = other.pace;
            smallest = other.smallest;
            largest = other.largest;
            countStep = other.countStep;
            name = other.name;
        }

        public boolean enabled() { return name == null ? on.get() : ScriptState.enabled(name, on.get()); }
        public double maxDistance() { return distance.get(); }
        public double density() { return thickness.get() / 100.0; }
        public double speed() { return pace.get() / 100.0; }
        public int particleCount() { return count.get() * countStep; }
        public double minSize() { return smallest.get() / 10.0; }
        public double maxSize() { return largest.get() / 10.0; }
    }
}
