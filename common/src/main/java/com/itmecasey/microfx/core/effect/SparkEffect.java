package com.itmecasey.microfx.core.effect;

import com.itmecasey.microfx.core.config.MicroFxConfig;
import com.itmecasey.microfx.core.pool.Kind;
import com.itmecasey.microfx.core.pool.Priority;
import com.itmecasey.microfx.script.ScriptState;

import java.util.Arrays;

/** Embers on a repeater or comparator that is switching quickly. */
public final class SparkEffect implements ClientMicroEffect {
    private static final int SLOTS = 1024;
    private static final int[] COLORS = {0xFFFF2A12, 0xFFFF4A14, 0xFFFF7A18, 0xFFFF9E2C};

    private final FxEngine engine;
    private final MicroFxConfig.Sparks config;
    private final long[] positions = new long[SLOTS];
    private final long[] toggled = new long[SLOTS];
    private long now;

    public SparkEffect(FxEngine engine, MicroFxConfig.Sparks config) {
        this.engine = engine;
        this.config = config;
        reset();
    }

    @Override
    public String id() {
        return "redstone_sparks";
    }

    @Override
    public void tick(long gameTime) {
        now = gameTime;
    }

    @Override
    public void reset() {
        Arrays.fill(toggled, Long.MIN_VALUE / 2);
    }

    /** A repeater or comparator turned on or off. Sparks when it last did so within the configured window. */
    public void toggle(long position, int blockX, int blockY, int blockZ) {
        int slot = (int) ((position * 0x9E3779B97F4A7C15L) >>> 54);
        boolean rapid = positions[slot] == position && now - toggled[slot] <= config.minToggleWindowTicks();
        positions[slot] = position;
        toggled[slot] = now;
        if (!rapid || !engine.culler.visible(blockX + 0.5, blockY + 0.2, blockZ + 0.5, config.maxDistance())
                || !ScriptState.allow(id(), blockX + 0.5, blockY + 0.2, blockZ + 0.5)) {
            return;
        }
        int sparks = engine.count(6 * config.density());
        for (int i = 0; i < sparks; i++) {
            engine.spawn(config, Priority.SPARK, Kind.SPARK,
                    blockX + 0.2 + engine.random() * 0.6, blockY + 0.2, blockZ + 0.2 + engine.random() * 0.6,
                    (engine.random() - 0.5f) * 0.05f, 0.04f + engine.random() * 0.04f, (engine.random() - 0.5f) * 0.05f,
                    COLORS[(int) (engine.random() * COLORS.length)], 8 + (int) (engine.random() * 8));
        }
    }
}
