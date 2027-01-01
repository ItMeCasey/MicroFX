package com.itmecasey.microfx.client.mixin;

import com.itmecasey.microfx.client.FxRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Each first-person hand, after the game has drawn it. Fabric has no event for this, and the loaders' events on 1.x come
 * before the item is drawn, so one mixin serves them all.
 */
@Mixin(ItemInHandRenderer.class)
abstract class ItemInHandRendererMixin {
    @Inject(method = "renderArmWithItem", at = @At("TAIL"))
    private void microfx$hand(AbstractClientPlayer player, float partial, float pitch, InteractionHand hand, float swing,
                              ItemStack stack, float equip, PoseStack pose, MultiBufferSource buffers, int light,
                              CallbackInfo info) {
        if (FxRenderer.instance != null && !player.isScoping()) {
            FxRenderer.instance.hand(stack, hand, swing, equip, partial, pose, buffers);
        }
    }
}
