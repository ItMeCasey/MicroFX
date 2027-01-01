package com.itmecasey.microfx.neoforge;

import com.itmecasey.microfx.ModInfo;
import com.itmecasey.microfx.client.FxRenderer;
import com.itmecasey.microfx.client.MicroFxSetup;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;

@Mod(value = ModInfo.ID, dist = Dist.CLIENT)
public final class NeoForgeClient {
    public NeoForgeClient() {
        FxRenderer renderer = MicroFxSetup.start(FMLPaths.GAMEDIR.get());
        // core-bypass: Core has no world rendering hook, and only this mod needs one
        NeoForge.EVENT_BUS.addListener(RenderLevelStageEvent.class, event -> {
            if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
                renderer.render(Minecraft.getInstance().level, event.getCamera(), event.getFrustum(),
                        event.getPartialTick().getGameTimeDeltaPartialTick(false), new Matrix4f());
            }
        });
    }
}
