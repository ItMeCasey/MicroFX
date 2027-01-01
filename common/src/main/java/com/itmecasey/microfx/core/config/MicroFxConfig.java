package com.itmecasey.microfx.core.config;

/** Read-only view of the settings. Each loader implements it over its own config system. */
public interface MicroFxConfig {
    int MAX_LIVE_HARD_LIMIT = 4096;

    boolean enabled();

    int maxLiveParticles();

    int maxSpawnsPerTick();

    Dust groundDust();

    Sparks redstoneSparks();

    Foam waterFoam();

    Debris directionalDebris();

    Module caveDust();

    Module waterfallMist();

    interface Module {
        boolean enabled();

        double maxDistance();

        double intensity();
    }

    interface Dust extends Module {
        double minDeceleration();
    }

    interface Sparks extends Module {
        int minToggleWindowTicks();
    }

    interface Foam extends Module {
        int scanIntervalTicks();
    }

    interface Debris extends Module {
        double velocityBias();
    }
}
