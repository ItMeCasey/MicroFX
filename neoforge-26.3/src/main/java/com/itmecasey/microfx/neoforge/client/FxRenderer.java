package com.itmecasey.microfx.neoforge.client;

import com.itmecasey.microfx.ModInfo;
import com.itmecasey.microfx.core.config.MicroFxConfig;
import com.itmecasey.microfx.core.pool.Kind;
import com.itmecasey.microfx.core.pool.ParticlePool;
import com.itmecasey.microfx.core.pool.Priority;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.BlockAndLightGetter;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import org.joml.Vector3fc;

/** Draws the pool as small quads with vanilla's translucent particle pipeline, so shader packs treat them as particles. */
final class FxRenderer {
    private static final int FULL_BRIGHT = 0xF000F0;
    private static final float DUST_HALF = 0.06f, SPARK_HALF = 0.032f, FOAM_HALF = 0.028f, MIST_HALF = 0.09f, MOTE_HALF = 0.018f;
    private static final Priority[] ORDER = Priority.values();

    private final FxRuntime runtime;
    private final RenderType type = RenderType.create("microfx_particle",
            RenderSetup.builder(SingleQuadParticle.Layer.TRANSLUCENT.pipeline())
                    .setOitPipelines(SingleQuadParticle.Layer.TRANSLUCENT.oitPipelineSet())
                    .sortOnUpload()
                    .withTexture("Sampler0", Identifier.fromNamespaceAndPath(ModInfo.ID, "textures/particle/pixel.png"))
                    .useLightmap()
                    .createRenderSetup());
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
    private final SubmitNodeCollector.CustomGeometryRenderer draw = this::draw;

    // The frame's copy of the pool: four corners per quad, camera-relative.
    private final float[] corners = new float[MicroFxConfig.MAX_LIVE_HARD_LIMIT * 12];
    private final int[] colors = new int[MicroFxConfig.MAX_LIVE_HARD_LIMIT];
    private final int[] lights = new int[MicroFxConfig.MAX_LIVE_HARD_LIMIT];
    private int quads;

    FxRenderer(FxRuntime runtime) {
        this.runtime = runtime;
    }

    void extract(ExtractLevelRenderStateEvent event) {
        quads = 0;
        Camera camera = event.getCamera();
        Vec3 eye = camera.position();
        runtime.frustum = event.getFrustum();
        runtime.engine.culler.camera(eye.x, eye.y, eye.z);
        if (!runtime.engine.active()) {
            return;
        }
        float partial = event.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Vector3fc left = camera.leftVector();
        Vector3fc up = camera.upVector();
        ParticlePool pool = runtime.engine.pool;
        for (Priority priority : ORDER) {
            for (int slot = pool.first(priority); slot != ParticlePool.NONE; slot = pool.next(slot)) {
                byte kind = pool.kind[slot];
                float age = (pool.age[slot] + partial) / pool.life[slot];
                double x = pool.x[slot], y = pool.y[slot], z = pool.z[slot];
                if (kind != Kind.FOAM) {
                    // Carried forward through the current tick, so that it moves smoothly.
                    x += pool.vx[slot] * partial;
                    y += pool.vy[slot] * partial;
                    z += pool.vz[slot] * partial;
                }
                pos.set((int) Math.floor(x), (int) Math.floor(y + 0.05), (int) Math.floor(z));
                int color = pool.argb[slot];
                int light = kind == Kind.SPARK ? FULL_BRIGHT : light(event.getLevel());
                int base = quads * 12;
                float cx = (float) (x - eye.x), cy = (float) (y - eye.y), cz = (float) (z - eye.z);
                float fade;
                if (kind == Kind.FOAM) {
                    fade = (float) Math.sin(Math.PI * Math.min(1, age));
                    float nx = pool.vx[slot], nz = pool.vz[slot];
                    // Out from the edge and back again.
                    float wash = pool.vy[slot] * fade;
                    cx += nx * wash;
                    cz += nz * wash;
                    float half = FOAM_HALF * (0.7f + 0.2f * (slot & 3));
                    corner(base, cx - half, cy, cz - half);
                    // Wound to face up.
                    corner(base + 3, cx + half, cy, cz - half);
                    corner(base + 6, cx + half, cy, cz + half);
                    corner(base + 9, cx - half, cy, cz + half);
                } else {
                    // Motes appear out of nowhere in front of you, so they ease in too.
                    fade = kind == Kind.MOTE ? (float) Math.sin(Math.PI * Math.min(1, age)) : Math.min(1, 2 * (1 - age));
                    float half = kind == Kind.SPARK ? SPARK_HALF : kind == Kind.MIST ? MIST_HALF
                            : kind == Kind.MOTE ? MOTE_HALF : DUST_HALF;
                    float lx = left.x() * half, ly = left.y() * half, lz = left.z() * half;
                    float ux = up.x() * half, uy = up.y() * half, uz = up.z() * half;
                    corner(base, cx + lx - ux, cy + ly - uy, cz + lz - uz);
                    corner(base + 3, cx + lx + ux, cy + ly + uy, cz + lz + uz);
                    corner(base + 6, cx - lx + ux, cy - ly + uy, cz - lz + uz);
                    corner(base + 9, cx - lx - ux, cy - ly - uy, cz - lz - uz);
                }
                colors[quads] = (int) ((color >>> 24) * Math.max(0, fade)) << 24 | color & 0xFFFFFF;
                lights[quads] = light;
                quads++;
            }
        }
    }

    /** The brighter of this cell and the one above: inside a slab or stair the cell itself is black. */
    private int light(BlockAndLightGetter level) {
        int block = level.getBrightness(LightLayer.BLOCK, pos), sky = level.getBrightness(LightLayer.SKY, pos);
        pos.move(0, 1, 0);
        return Math.max(block, level.getBrightness(LightLayer.BLOCK, pos)) << 4
                | Math.max(sky, level.getBrightness(LightLayer.SKY, pos)) << 20;
    }

    private void corner(int at, float x, float y, float z) {
        corners[at] = x;
        corners[at + 1] = y;
        corners[at + 2] = z;
    }

    void submit(SubmitCustomGeometryEvent event) {
        if (quads > 0) {
            event.getSubmitNodeCollector().submitCustomGeometry(event.getPoseStack(), type, draw);
        }
    }

    private void draw(PoseStack.Pose pose, VertexConsumer buffer) {
        for (int quad = 0; quad < quads; quad++) {
            for (int i = 0; i < 4; i++) {
                // Reversed, so that the front face is the one seen.
                int at = quad * 12 + (3 - i) * 3;
                buffer.addVertex(pose, corners[at], corners[at + 1], corners[at + 2])
                        .setColor(colors[quad])
                        .setUv(i < 2 ? 0 : 1, i == 0 || i == 3 ? 1 : 0)
                        .setLight(lights[quad]);
            }
        }
    }
}
