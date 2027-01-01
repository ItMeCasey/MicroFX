package com.itmecasey.microfx.fabric;

import com.itmecasey.microfx.client.FxRenderer;
import com.itmecasey.microfx.client.MicroFxSetup;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.loader.api.FabricLoader;
import org.joml.Matrix4f;

public final class FabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        FxRenderer renderer = MicroFxSetup.start(FabricLoader.getInstance().getGameDir());
        // core-bypass: Core has no world rendering hook, and only this mod needs one
        WorldRenderEvents.AFTER_TRANSLUCENT.register(context -> renderer.render(context.world(), context.camera(),
                context.frustum(), context.tickCounter().getGameTimeDeltaPartialTick(false), new Matrix4f()));
    }
}
