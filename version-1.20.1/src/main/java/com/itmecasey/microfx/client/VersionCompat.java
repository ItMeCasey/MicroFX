package com.itmecasey.microfx.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.alchemy.PotionUtils;
import org.joml.Matrix4f;

/** What differs on 1.20.1. */
final class VersionCompat {
    private static BufferBuilder buffer;

    private VersionCompat() {
    }

    static ResourceLocation id(String namespace, String path) {
        return ResourceLocation.tryBuild(namespace, path);
    }

    static int tint(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && (tag.contains("Potion") || tag.contains("CustomPotionEffects") || tag.contains("CustomPotionColor"))
                ? PotionUtils.getColor(stack) & 0xFFFFFF : 0x80C0FF;
    }

    /** From camera-relative world space to view space: the level render's own pose. */
    static Matrix4f worldTransform(Camera camera, Matrix4f view) {
        return view;
    }

    /** The vertices carry the whole view transform, whatever the level render has left on the stack. */
    static void pushIdentityView() {
        PoseStack stack = RenderSystem.getModelViewStack();
        stack.pushPose();
        stack.setIdentity();
        RenderSystem.applyModelViewMatrix();
    }

    static void popView() {
        RenderSystem.getModelViewStack().popPose();
        RenderSystem.applyModelViewMatrix();
    }

    static void begin(ResourceLocation texture) {
        RenderSystem.setShader(GameRenderer::getParticleShader);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.setShaderTexture(0, texture);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        Minecraft.getInstance().gameRenderer.lightTexture().turnOnLightLayer();
        buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
    }

    static void vertex(Matrix4f transform, float x, float y, float z, float u, float v, int argb, int light) {
        buffer.vertex(transform, x, y, z).uv(u, v)
                .color(argb >> 16 & 255, argb >> 8 & 255, argb & 255, argb >>> 24).uv2(light).endVertex();
    }

    static void end() {
        Tesselator.getInstance().end();
        buffer = null;
        Minecraft.getInstance().gameRenderer.lightTexture().turnOffLightLayer();
        RenderSystem.disableBlend();
    }
}
