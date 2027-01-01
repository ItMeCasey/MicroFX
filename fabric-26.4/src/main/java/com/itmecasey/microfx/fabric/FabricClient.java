package com.itmecasey.microfx.fabric;

import com.itmecasey.microfx.client.FxRenderer;
import com.itmecasey.microfx.client.MicroFxSetup;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.loader.api.FabricLoader;

public final class FabricClient implements ClientModInitializer {
    /** For the first-person hand mixin; null until the client has started. */
    public static FxRenderer renderer;

    @Override
    public void onInitializeClient() {
        // core-bypass: Core has no game directory call
        FxRenderer started = MicroFxSetup.start(FabricLoader.getInstance().getGameDir());
        renderer = started;
        // core-bypass: Core has no world rendering hook, and only this mod needs one
        LevelExtractionEvents.END_EXTRACTION.register(context -> started.extract(context.level(), context.camera(),
                context.camera().getCullFrustum(), context.deltaTracker().getGameTimeDeltaPartialTick(false)));
        // core-bypass: Core has no world rendering hook, and only this mod needs one
        LevelRenderEvents.COLLECT_SUBMITS.register(
                context -> started.submit(context.submitNodeCollector(), context.poseStack()));
    }
}
