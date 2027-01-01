package com.itmecasey.microfx.core.effect;

import com.itmecasey.microfx.core.config.MicroFxConfig;
import com.itmecasey.microfx.core.pool.Kind;
import com.itmecasey.microfx.core.pool.Priority;
import com.itmecasey.microfx.script.ScriptState;

/** Specks hanging in the air underground, picked at random around the camera. */
public final class CaveDustEffect implements ClientMicroEffect {
    private static final int TRIES = 40;

    private final FxEngine engine;
    private final MicroFxConfig.Module config;
    private final CaveView world;

    public CaveDustEffect(FxEngine engine, MicroFxConfig.Module config, CaveView world) {
        this.engine = engine;
        this.config = config;
        this.world = world;
    }

    @Override
    public String id() {
        return "cave_dust";
    }

    @Override
    public void reset() {
    }

    @Override
    public void tick(long gameTime) {
        // Scripts are asked once a tick, about the camera, not once for every spot tried.
        if (!config.enabled() || !ScriptState.allow(id(), engine.culler.cameraX(), engine.culler.cameraY(),
                engine.culler.cameraZ())) {
            return;
        }
        double range = config.maxDistance();
        int tries = engine.count(TRIES * config.density());
        for (int i = 0; i < tries; i++) {
            double x = engine.culler.cameraX() + (engine.random() - 0.5) * 2 * range;
            double y = engine.culler.cameraY() + (engine.random() - 0.5) * range;
            double z = engine.culler.cameraZ() + (engine.random() - 0.5) * 2 * range;
            if (!engine.culler.visible(x, y, z, range)
                    || !world.isCaveAir((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z))) {
                continue;
            }
            engine.spawn(config, Priority.FOAM, Kind.MOTE, x, y, z,
                    (engine.random() - 0.5f) * 0.006f, -0.001f - engine.random() * 0.003f,
                    (engine.random() - 0.5f) * 0.006f, 0xB0D8CCB8, 60 + (int) (engine.random() * 60));
        }
    }
}
