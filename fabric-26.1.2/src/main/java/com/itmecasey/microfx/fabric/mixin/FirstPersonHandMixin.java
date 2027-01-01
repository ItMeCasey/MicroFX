package com.itmecasey.microfx.fabric.mixin;

import com.itmecasey.microfx.fabric.FabricClient;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fabric has no first-person hand event. This runs once for each hand, before the game's own hand transforms. */
@Mixin(ItemInHandRenderer.class)
abstract class FirstPersonHandMixin {
    @Inject(method = "renderArmWithItem", at = @At("HEAD"))
    private void microfx$hand(AbstractClientPlayer player, float partial, float xRot, InteractionHand hand, float swing, ItemStack stack, float equip,
                             PoseStack pose, SubmitNodeCollector collector, int light, CallbackInfo info) {
        if (FabricClient.renderer != null) {
            FabricClient.renderer.hand(stack, hand, swing, equip, partial, pose, collector);
        }
    }
}
