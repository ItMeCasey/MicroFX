package com.itmecasey.microfx.forge.mixin;

import com.itmecasey.microfx.forge.ForgeClient;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** core-bypass: Forge has no event for adding level geometry, so the particles join after the level's own features. */
@Mixin(LevelRenderer.class)
abstract class LevelRendererMixin {
    @Inject(method = "submitFeatures", at = @At("TAIL"))
    private void microfx$particles(LevelRenderState state, SubmitNodeCollector collector, boolean flag, CallbackInfo info) {
        ForgeClient.level(new PoseStack(), collector);
    }
}
