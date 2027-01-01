package com.itmecasey.microfx.core;

import com.itmecasey.microfx.core.config.MicroFxConfig;

/** In-memory settings with the shipped defaults; tests change the fields. */
final class StubConfig implements MicroFxConfig {
    boolean enabled = true;
    int live = 800, perTick = 32, window = 6, interval = 10;
    int count = 2000;
    double intensity = 1.0, minDeceleration = 0.08, bias = 0.65;

    public boolean enabled() { return enabled; }
    public int maxLiveParticles() { return live; }
    public int maxSpawnsPerTick() { return perTick; }

    private abstract class Base implements Module {
        public boolean enabled() { return true; }
        public double maxDistance() { return 28; }
        public double density() { return intensity; }
        public int particleCount() { return count; }
        public double speed() { return 1; }
        public double minSize() { return 0.5; }
        public double maxSize() { return 1.2; }
    }

    public Dust groundDust() {
        class D extends Base implements Dust {
            public double minDeceleration() { return minDeceleration; }
        }
        return new D();
    }

    public Sparks redstoneSparks() {
        class S extends Base implements Sparks {
            public int minToggleWindowTicks() { return window; }
        }
        return new S();
    }

    public Foam waterFoam() {
        class F extends Base implements Foam {
            public double maxDistance() { return 48; }
            public int scanIntervalTicks() { return interval; }
        }
        return new F();
    }

    public Module caveDust() {
        return new Base() { };
    }

    public Module waterfallMist() {
        return new Base() { };
    }

    public boolean itemEffects() { return true; }

    public Module itemAura(com.itmecasey.microfx.core.aura.AuraStyle style) {
        return new Base() { };
    }

    public Debris directionalDebris() {
        class B extends Base implements Debris {
            public double velocityBias() { return bias; }
        }
        return new B();
    }
}
