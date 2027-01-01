package com.itmecasey.microfx.forge;

import com.itmecasey.microfx.client.FxRenderer;
import com.itmecasey.microfx.client.MicroFxSetup;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.fml.loading.FMLPaths;

public final class ForgeClient {
    private static FxRenderer renderer;

    private ForgeClient() {
    }

    static void start() {
        renderer = MicroFxSetup.start(FMLPaths.GAMEDIR.get());
        // core-bypass: Core has no first-person hand hook, and only this mod needs one
        RenderHandEvent.BUS.addListener((RenderHandEvent event) -> renderer.hand(event.getItemStack(), event.getHand(),
                event.getSwingProgress(), event.getEquipProgress(), event.getPartialTick(), event.getPoseStack(),
                event.getNodeCollector()));
    }

    /** Called by the level renderer mixin once a frame: Forge has no event for adding level geometry. */
    public static void level(PoseStack pose, SubmitNodeCollector collector) {
        Minecraft minecraft = Minecraft.getInstance();
        if (renderer == null || minecraft.level == null) {
            return;
        }
        Camera camera = minecraft.gameRenderer.getMainCamera();
        // core-bypass: Core has no world rendering hook, and only this mod needs one
        renderer.extract(minecraft.level, camera, camera.getCullFrustum(),
                minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false));
        // core-bypass: Core has no world rendering hook, and only this mod needs one
        renderer.submit(collector, pose);
    }
}
