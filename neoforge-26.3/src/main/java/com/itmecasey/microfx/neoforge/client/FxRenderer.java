package com.itmecasey.microfx.neoforge.client;

import com.itmecasey.microfx.ModInfo;
import net.minecraft.world.entity.Pose;
import org.joml.Vector3f;
import org.joml.Matrix4f;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.InteractionHand;
import net.minecraft.util.Mth;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.client.Minecraft;
import com.itmecasey.microfx.core.aura.AuraStyle;
import com.itmecasey.microfx.core.aura.Aura;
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
    private static final Priority[] ORDER = Priority.values();

    private final FxRuntime runtime;
    private final RenderType type = type(Identifier.fromNamespaceAndPath(ModInfo.ID, "textures/particle/pixel.png"));
    private final RenderType[] glyphs = new RenderType[26];

    private static RenderType type(Identifier texture) {
        return RenderType.create("microfx_particle",
                RenderSetup.builder(SingleQuadParticle.Layer.TRANSLUCENT.pipeline())
                        .setOitPipelines(SingleQuadParticle.Layer.TRANSLUCENT.oitPipelineSet())
                        .sortOnUpload()
                        .withTexture("Sampler0", texture)
                        .useLightmap()
                        .createRenderSetup());
    }
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
    private final SubmitNodeCollector.CustomGeometryRenderer draw = this::draw;

    // The frame's copy of the pool: four corners per quad, camera-relative.
    private static final int MAX_QUADS = MicroFxConfig.MAX_LIVE_HARD_LIMIT * 2;
    private final float[] corners = new float[MAX_QUADS * 12];
    private final int[] colors = new int[MAX_QUADS];
    private final int[] lights = new int[MAX_QUADS];
    private int quads;

    private final ItemAuras auras = new ItemAuras();
    private final Aura.Sample sample = new Aura.Sample();
    private final Letters world = new Letters();
    private final Matrix4f held = new Matrix4f();
    private final Vector3f point = new Vector3f();
    private final ItemStackRenderState model = new ItemStackRenderState();
    /** One per hand: what is submitted is drawn later in the frame. */
    private final Letters[] hands = {new Letters(), new Letters()};
    private final Quads[] handSpecks = {new Quads(), new Quads()};

    FxRenderer(FxRuntime runtime) {
        this.runtime = runtime;
    }

    void extract(ExtractLevelRenderStateEvent event) {
        quads = 0;
        world.clear();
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
                float step = partial * pool.speed[slot];
                float age = (pool.age[slot] + step) / pool.life[slot];
                double x = pool.x[slot], y = pool.y[slot], z = pool.z[slot];
                if (kind != Kind.FOAM) {
                    // Carried forward through the current tick, so that it moves smoothly.
                    x += pool.vx[slot] * step;
                    y += pool.vy[slot] * step;
                    z += pool.vz[slot] * step;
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
                    float half = pool.size[slot] / 32;
                    corner(base, cx - half, cy, cz - half);
                    // Wound to face up.
                    corner(base + 3, cx + half, cy, cz - half);
                    corner(base + 6, cx + half, cy, cz + half);
                    corner(base + 9, cx - half, cy, cz + half);
                } else {
                    // Motes appear out of nowhere in front of you, so they ease in too.
                    fade = kind == Kind.MOTE ? (float) Math.sin(Math.PI * Math.min(1, age)) : Math.min(1, 2 * (1 - age));
                    float half = pool.size[slot] / 32;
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
        holders(event, camera, eye, partial);
    }

    /** Items in other hands, in your own when seen from outside, and lying on the ground. */
    private void holders(ExtractLevelRenderStateEvent event, Camera camera, Vec3 eye, float partial) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!runtime.config.itemEffects() || minecraft.level == null) {
            return;
        }
        float time = runtime.ticks() + partial;
        Vector3fc left = camera.leftVector(), up = camera.upVector();
        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity.isInvisible()) {
                continue;
            }
            if (entity instanceof ItemEntity dropped) {
                around(dropped.getItem(), entity, 0, 0.3, 0, partial, time, eye, left, up);
            } else if (entity instanceof LivingEntity living && !living.isSpectator()
                    && (entity != minecraft.player || camera.isDetached())
                    // Lying, swimming and gliding put the hands somewhere else.
                    && (living.getPose() == Pose.STANDING || living.getPose() == Pose.CROUCHING)) {
                float yaw = (float) Math.toRadians(living.yBodyRotO
                        + Mth.wrapDegrees(living.yBodyRot - living.yBodyRotO) * partial);
                double forwardX = -Math.sin(yaw), forwardZ = Math.cos(yaw);
                for (int hand = 0; hand < 2; hand++) {
                    boolean main = hand == 0;
                    boolean rightSide = main == (living.getMainArm() == HumanoidArm.RIGHT);
                    double side = (rightSide ? 1 : -1) * living.getBbWidth() * 0.65;
                    around(main ? living.getMainHandItem() : living.getOffhandItem(), entity,
                            -forwardZ * side + forwardX * 0.2, living.getBbHeight() * 0.44,
                            forwardX * side + forwardZ * 0.2, partial, time + hand * 7, eye, left, up);
                }
            }
        }
    }

    private void around(ItemStack stack, Entity entity, double dx, double dy, double dz, float partial, float time,
                        Vec3 eye, Vector3fc left, Vector3fc up) {
        AuraStyle style = auras.style(stack);
        if (style == null) {
            return;
        }
        MicroFxConfig.Module look = runtime.config.itemAura(style);
        if (!look.enabled()) {
            return;
        }
        double x = Mth.lerp(partial, entity.xo, entity.getX()) + dx;
        double y = Mth.lerp(partial, entity.yo, entity.getY()) + dy;
        double z = Mth.lerp(partial, entity.zo, entity.getZ()) + dz;
        if (!runtime.engine.culler.visible(x, y, z, look.maxDistance(), 0.6)) {
            return;
        }
        float spread = 0.3f * (float) Math.max(0.2, 2 - look.density());
        int n = count(look);
        int tint = style == AuraStyle.POTION ? ItemAuras.tint(stack) : 0;
        double low = Math.min(look.minSize(), look.maxSize()), high = Math.max(look.minSize(), look.maxSize());
        boolean longItem = entity instanceof LivingEntity && ItemAuras.isLong(stack);
        float forwardX = 0, forwardZ = 0;
        if (longItem) {
            LivingEntity holder = (LivingEntity) entity;
            float yaw = (float) Math.toRadians(holder.yBodyRotO
                    + Mth.wrapDegrees(holder.yBodyRot - holder.yBodyRotO) * partial);
            forwardX = -Mth.sin(yaw);
            forwardZ = Mth.cos(yaw);
        }
        for (int i = 0; i < n && quads < MAX_QUADS; i++) {
            Aura.sample(style, i, n, time * (float) look.speed(), entity.getId(), tint, sample);
            if (sample.alpha <= 0.02f) {
                continue;
            }
            float cx, cy, cz;
            if (longItem) {
                // A tool in a hanging arm points ahead, almost level.
                float along = (i + 0.5f) / n * 0.95f + sample.y * 0.04f;
                float across = sample.x * spread * 0.35f;
                cx = (float) (x - eye.x) + forwardX * along - forwardZ * across;
                cy = (float) (y - eye.y) + along * 0.1f + sample.z * spread * 0.35f;
                cz = (float) (z - eye.z) + forwardZ * along + forwardX * across;
            } else {
                cx = (float) (x - eye.x) + sample.x * spread;
                cy = (float) (y - eye.y) + sample.y * spread;
                cz = (float) (z - eye.z) + sample.z * spread;
            }
            float half = (float) (low + sample.size * (high - low)) / 32;
            int argb = (int) (255 * Math.min(1, sample.alpha)) << 24 | sample.rgb;
            if (sample.letter >= 0) {
                world.add(sample.letter, cx, cy, cz, half, left.x(), left.y(), left.z(), up.x(), up.y(), up.z(), argb);
                continue;
            }
            billboard(corners, quads * 12, cx, cy, cz, half, left.x(), left.y(), left.z(), up.x(), up.y(), up.z());
            colors[quads] = argb;
            lights[quads] = FULL_BRIGHT;
            quads++;
        }
    }

    private int count(MicroFxConfig.Module look) {
        int n = look.particleCount();
        return Minecraft.getInstance().options.particles().get() == ParticleStatus.DECREASED ? (n + 1) / 2 : n;
    }

    /** The items in your own first-person view, drawn in the hand's own space so that they sit around it. */
    void hand(RenderHandEvent event) {
        ItemStack stack = event.getItemStack();
        if (!runtime.engine.active() || !runtime.config.itemEffects()) {
            return;
        }
        AuraStyle style = auras.style(stack);
        if (style == null || !runtime.config.itemAura(style).enabled()) {
            return;
        }
        MicroFxConfig.Module look = runtime.config.itemAura(style);
        Minecraft minecraft = Minecraft.getInstance();
        // Eating, drawing a bow and the like move the item in ways these particles do not follow.
        if (minecraft.player.isUsingItem() && minecraft.player.getUsedItemHand() == event.getHand()) {
            return;
        }
        int index = event.getHand() == InteractionHand.MAIN_HAND ? 0 : 1;
        boolean rightSide = (index == 0) == (minecraft.player.getMainArm() == HumanoidArm.RIGHT);
        float side = rightSide ? 1 : -1;
        boolean block = isBlockModel(stack);
        boolean longItem = !block && ItemAuras.isLong(stack);
        pose(side, event.getSwingProgress(), event.getEquipProgress(), block);
        float k = (float) Math.max(0.2, 2 - look.density());
        float time = (runtime.ticks() + event.getPartialTick() + index * 7) * (float) look.speed();
        int n = count(look);
        int tint = style == AuraStyle.POTION ? ItemAuras.tint(stack) : 0;
        double low = Math.min(look.minSize(), look.maxSize()), high = Math.max(look.minSize(), look.maxSize());
        Quads specks = handSpecks[index];
        Letters letters = hands[index];
        specks.count = 0;
        letters.clear();
        for (int i = 0; i < n && specks.count < Quads.MAX; i++) {
            Aura.sample(style, i, n, time, index, tint, sample);
            if (sample.alpha <= 0.02f) {
                continue;
            }
            // Half size: this is much closer to the eye than anything in the world.
            float half = (float) (low + sample.size * (high - low)) / 64;
            // Where it is on the item, before the game's hand transforms.
            if (block) {
                point.set(sample.x * 0.7f * k, sample.y * 0.7f * k, sample.z * 0.7f * k);
            } else if (longItem) {
                // The tool sprite runs corner to corner: spread the particles from the grip to the tip.
                float along = ((i + 0.5f) / n * 2 - 1) * 0.62f + sample.y * 0.08f;
                float across = sample.x * 0.16f * k;
                point.set((along + across) * 0.707f, (along - across) * 0.707f, sample.z * 0.16f * k);
            } else {
                point.set(sample.x * 0.42f * k, sample.y * 0.42f * k, sample.z * 0.25f * k);
            }
            held.transformPosition(point);
            float cx = point.x, cy = point.y, cz = point.z;
            int argb = (int) (255 * Math.min(1, sample.alpha)) << 24 | sample.rgb;
            if (sample.letter >= 0) {
                letters.add(sample.letter, cx, cy, cz, half, -1, 0, 0, 0, 1, 0, argb);
            } else {
                specks.add(cx, cy, cz, half, argb);
            }
        }
        PoseStack pose = event.getPoseStack();
        if (specks.count > 0) {
            event.getSubmitNodeCollector().submitCustomGeometry(pose, type, specks.draw);
        }
        letters.submit(event.getSubmitNodeCollector(), pose);
    }

    /**
     * The game's own first-person transforms: the swing, the arm's place and the model's display transform (the values of
     * vanilla's handheld, generated and block models).
     */
    private void pose(float side, float swing, float equip, boolean block) {
        float root = Mth.sqrt(swing);
        held.identity()
                .translate(side * -0.4f * Mth.sin(root * Mth.PI), 0.2f * Mth.sin(root * Mth.TWO_PI),
                        -0.2f * Mth.sin(swing * Mth.PI))
                .translate(side * 0.56f, -0.52f - equip * 0.6f, -0.72f)
                .rotateY(side * (45 - 20 * Mth.sin(swing * swing * Mth.PI)) * Mth.DEG_TO_RAD)
                .rotateZ(side * -20 * Mth.sin(root * Mth.PI) * Mth.DEG_TO_RAD)
                .rotateX(-80 * Mth.sin(root * Mth.PI) * Mth.DEG_TO_RAD)
                .rotateY(side * -45 * Mth.DEG_TO_RAD);
        if (block) {
            held.rotateY(side * 45 * Mth.DEG_TO_RAD).scale(0.4f);
        } else {
            held.translate(side * 1.13f / 16, 3.2f / 16, 1.13f / 16)
                    .rotateXYZ(0, -90 * Mth.DEG_TO_RAD, 25 * Mth.DEG_TO_RAD)
                    .scale(0.68f);
        }
    }

    /** Whether the item is drawn as a solid block rather than a flat picture. */
    private boolean isBlockModel(ItemStack stack) {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.getItemModelResolver().updateForTopItem(model, stack, ItemDisplayContext.FIRST_PERSON_RIGHT_HAND,
                minecraft.level, minecraft.player, 0);
        return model.usesBlockLight();
    }

    /** Four corners of a square facing the viewer: left-bottom, left-top, right-top, right-bottom. */
    private static void billboard(float[] to, int at, float x, float y, float z, float half,
                                  float leftX, float leftY, float leftZ, float upX, float upY, float upZ) {
        float lx = leftX * half, ly = leftY * half, lz = leftZ * half;
        float ux = upX * half, uy = upY * half, uz = upZ * half;
        to[at] = x + lx - ux;
        to[at + 1] = y + ly - uy;
        to[at + 2] = z + lz - uz;
        to[at + 3] = x + lx + ux;
        to[at + 4] = y + ly + uy;
        to[at + 5] = z + lz + uz;
        to[at + 6] = x - lx + ux;
        to[at + 7] = y - ly + uy;
        to[at + 8] = z - lz + uz;
        to[at + 9] = x - lx - ux;
        to[at + 10] = y - ly - uy;
        to[at + 11] = z - lz - uz;
    }

    private static void emit(PoseStack.Pose pose, VertexConsumer buffer, float[] from, int quad, int color, int light,
                             boolean mirror) {
        for (int i = 0; i < 4; i++) {
            // Reversed, so that the front face is the one seen.
            int at = quad * 12 + (3 - i) * 3;
            buffer.addVertex(pose, from[at], from[at + 1], from[at + 2])
                    .setColor(color)
                    .setUv((i < 2) != mirror ? 0 : 1, i == 0 || i == 3 ? 1 : 0)
                    .setLight(light);
        }
    }

    /** The specks of one hand. */
    private static final class Quads {
        static final int MAX = 128;
        final float[] corners = new float[MAX * 12];
        final int[] colors = new int[MAX];
        int count;
        final SubmitNodeCollector.CustomGeometryRenderer draw = (pose, buffer) -> {
            for (int quad = 0; quad < count; quad++) {
                emit(pose, buffer, corners, quad, colors[quad], FULL_BRIGHT, false);
            }
        };

        void add(float x, float y, float z, float half, int color) {
            billboard(corners, count * 12, x, y, z, half, -1, 0, 0, 0, 1, 0);
            colors[count++] = color;
        }
    }

    /** Enchanting alphabet letters, drawn one texture at a time. */
    private final class Letters {
        static final int MAX = 512;
        private final float[] corners = new float[MAX * 12];
        private final int[] colors = new int[MAX];
        private final int[] letters = new int[MAX];
        private int count, used;
        private final SubmitNodeCollector.CustomGeometryRenderer[] draws = new SubmitNodeCollector.CustomGeometryRenderer[26];

        Letters() {
            for (int letter = 0; letter < 26; letter++) {
                int mine = letter;
                draws[letter] = (pose, buffer) -> {
                    for (int quad = 0; quad < count; quad++) {
                        if (letters[quad] == mine) {
                            emit(pose, buffer, corners, quad, colors[quad], FULL_BRIGHT, true);
                        }
                    }
                };
            }
        }

        void clear() {
            count = 0;
            used = 0;
        }

        void add(int letter, float x, float y, float z, float half, float leftX, float leftY, float leftZ,
                 float upX, float upY, float upZ, int color) {
            if (count == MAX) {
                return;
            }
            billboard(corners, count * 12, x, y, z, half, leftX, leftY, leftZ, upX, upY, upZ);
            colors[count] = color;
            letters[count] = letter;
            used |= 1 << letter;
            count++;
        }

        void submit(SubmitNodeCollector collector, PoseStack pose) {
            for (int letter = 0; letter < 26; letter++) {
                if ((used & 1 << letter) != 0) {
                    collector.submitCustomGeometry(pose, glyph(letter), draws[letter]);
                }
            }
        }
    }

    private RenderType glyph(int letter) {
        if (glyphs[letter] == null) {
            glyphs[letter] = type(Identifier.withDefaultNamespace("textures/particle/sga_" + (char) ('a' + letter) + ".png"));
        }
        return glyphs[letter];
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
        world.submit(event.getSubmitNodeCollector(), event.getPoseStack());
    }

    private void draw(PoseStack.Pose pose, VertexConsumer buffer) {
        for (int quad = 0; quad < quads; quad++) {
            emit(pose, buffer, corners, quad, colors[quad], lights[quad], false);
        }
    }
}
