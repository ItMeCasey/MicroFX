package com.itmecasey.microfx.forge;

import com.itmecasey.microfx.client.FxRenderer;
import com.itmecasey.microfx.client.MicroFxSetup;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.loading.FMLPaths;
import org.joml.Matrix4f;

final class ForgeClient {
    private ForgeClient() {
    }

    static void install() {
        FxRenderer renderer = MicroFxSetup.start(FMLPaths.GAMEDIR.get());
        // core-bypass: Core has no world rendering hook, and only this mod needs one
        MinecraftForge.EVENT_BUS.addListener((RenderLevelStageEvent event) -> {
            if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
                renderer.render(Minecraft.getInstance().level, event.getCamera(), event.getFrustum(),
                        event.getPartialTick(), new Matrix4f());
            }
        });
    }
}
