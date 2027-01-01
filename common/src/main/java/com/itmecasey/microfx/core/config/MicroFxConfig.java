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

        /** How thickly the effect sheds particles; 1 is normal. For break debris, how tightly the chips are packed. */
        double density();

        /** Most of this effect's particles alive at once. For break debris, the chips of one block. */
        int particleCount();

        /** Smallest and largest particle, in pixels of a block's texture. */
        /** How fast the particles move and fade; 1 is normal. */
        double speed();

        double minSize();

        double maxSize();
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
