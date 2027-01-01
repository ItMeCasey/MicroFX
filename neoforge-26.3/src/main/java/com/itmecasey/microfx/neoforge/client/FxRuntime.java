package com.itmecasey.microfx.neoforge.client;

import com.itmecasey.microfx.core.config.MicroFxConfig;
import com.itmecasey.microfx.core.cull.ViewTest;
import com.itmecasey.microfx.core.effect.CaveDustEffect;
import com.itmecasey.microfx.core.effect.ClientMicroEffect;
import com.itmecasey.microfx.core.effect.DebrisBias;
import com.itmecasey.microfx.core.effect.DustEffect;
import com.itmecasey.microfx.core.effect.FoamEffect;
import com.itmecasey.microfx.core.effect.FxEngine;
import com.itmecasey.microfx.core.effect.SparkEffect;
import com.itmecasey.microfx.core.pool.Kind;
import com.itmecasey.microfx.script.ScriptState;
import com.itmecasey.microfx.neoforge.client.mixin.ParticleAccessor;
import com.itmecasey.microfx.neoforge.client.mixin.QuadParticleAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.TerrainParticle;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.level.block.DiodeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.function.IntSupplier;

/** Feeds the loader-independent effects from the client world. The mixins call in here. */
public final class FxRuntime implements ViewTest {
    public static FxRuntime instance;

    final MicroFxConfig config;
    final FxEngine engine;
    private final DustEffect dust;
    private final SparkEffect sparks;
    private final FoamEffect foam;
    private final ClientMicroEffect[] modules;
    private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
    private final double[] velocity = new double[3];
    private final IntSupplier groundColor = this::groundColor;
    private Entity watched;
    private boolean railed;
    private long ticks;
    private ClientLevel level;
    Frustum frustum;

    private Direction brokenFace;
    private Vec3 brokenLook;
    private int chipsLeft;
    private float chipShare;
    private boolean repeating;

    FxRuntime(MicroFxConfig config) {
        this.config = config;
        this.engine = new FxEngine(config, this);
        this.dust = new DustEffect(engine, config.groundDust());
        this.sparks = new SparkEffect(engine, config.redstoneSparks());
        this.foam = new FoamEffect(engine, config.waterFoam(), config.waterfallMist(), new ClientWaterView());
        this.modules = new ClientMicroEffect[] {dust, sparks, foam,
                new CaveDustEffect(engine, config.caveDust(), new ClientCaveView())};
    }

    /** Ticks since the game started, for things that move by the clock. */
    float ticks() {
        // Wraps once an hour, so that it stays exact as a float.
        return ticks % 72000;
    }

    public FxEngine engine() {
        return engine;
    }

    int liveParticles() {
        int live = 0;
        for (byte kind = Kind.DUST; kind <= Kind.MOTE; kind++) {
            live += engine.pool.live(kind);
        }
        return live;
    }

    public int foamSeams() {
        return foam.seams();
    }

    @Override
    public boolean inView(double x, double y, double z, double radius) {
        Frustum view = frustum;
        if (view == null) {
            return true;
        }
        // The middle and the ends of the sphere: enough for anything this small or for a foam scan column.
        return view.pointInFrustum(x, y, z) || view.pointInFrustum(x, y - radius, z) || view.pointInFrustum(x, y + radius, z)
                || view.pointInFrustum(x - radius, y, z) || view.pointInFrustum(x + radius, y, z)
                || view.pointInFrustum(x, y, z - radius) || view.pointInFrustum(x, y, z + radius);
    }

    void leave() {
        level = null;
        frustum = null;
        engine.clear();
        for (ClientMicroEffect module : modules) {
            module.reset();
        }
    }

    void tick(Minecraft minecraft) {
        if (minecraft.level != level) {
            leave();
            level = minecraft.level;
        }
        if (level == null || minecraft.player == null || minecraft.isPaused()) {
            return;
        }
        ParticleStatus status = minecraft.options.particles().get();
        FxEngine.Detail detail = status == ParticleStatus.MINIMAL ? FxEngine.Detail.MINIMAL
                : status == ParticleStatus.DECREASED ? FxEngine.Detail.DECREASED : FxEngine.Detail.ALL;
        // Our own count: the world's clock is corrected by the server and can jump.
        long time = ++ticks;
        engine.tick(detail, time, modules);
        if (engine.active() && config.groundDust().enabled()) {
            watchEntities(minecraft, time);
        }
    }

    private void watchEntities(Minecraft minecraft, long time) {
        double range = config.groundDust().maxDistance();
        for (Entity entity : level.entitiesForRendering()) {
            boolean cart = entity instanceof AbstractMinecart;
            if (!(cart || entity instanceof ItemEntity || entity instanceof LivingEntity)
                    || entity.isInvisible() || entity.isInWater() || entity.isPassenger() || entity.isSpectator()
                    || entity != minecraft.player
                    && !engine.culler.visible(entity.getX(), entity.getY(), entity.getZ(), range, 1.0)) {
                continue;
            }
            watched = entity;
            railed = cart && level.getBlockState(entity.blockPosition()).is(BlockTags.RAILS);
            dust.observe(entity.getId(), time, entity.getX(), entity.getY(), entity.getZ(),
                    entity.getX() - entity.xo, entity.getY() - entity.yo, entity.getZ() - entity.zo,
                    entity.onGround() || railed, entity == minecraft.player, groundColor);
        }
        watched = null;
    }

    private int groundColor() {
        BlockPos at = watched.blockPosition();
        cursor.set(at.getX(), (int) Math.floor(watched.getY() - (railed ? 0.5 : 0.1)), at.getZ());
        int rgb = level.getBlockState(cursor).getMapColor(level, cursor).col;
        return 0xF0000000 | (rgb == 0 ? 0x9C8F7A : rgb);
    }

    public void blockChanged(ClientLevel in, BlockPos pos, BlockState before, BlockState after) {
        if (in != level || !engine.active() || !config.redstoneSparks().enabled() || before.getBlock() != after.getBlock()
                || !(after.getBlock() instanceof DiodeBlock)
                || before.getValue(DiodeBlock.POWERED).equals(after.getValue(DiodeBlock.POWERED))) {
            return;
        }
        sparks.toggle(pos.asLong(), pos.getX(), pos.getY(), pos.getZ());
    }

    /** Remembers which way to throw the chips, if the block being destroyed is the one this player is breaking. */
    public void breakStarted(BlockPos pos) {
        if (repeating) {
            return;
        }
        brokenFace = null;
        Minecraft minecraft = Minecraft.getInstance();
        if (!engine.active() || !config.directionalDebris().enabled() || minecraft.player == null
                || !(minecraft.hitResult instanceof BlockHitResult hit) || !hit.getBlockPos().equals(pos)
                || !minecraft.options.keyAttack.isDown()
                || !engine.culler.visible(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                        config.directionalDebris().maxDistance(), 1.0)
                || !ScriptState.allow("directional_debris", pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5)) {
            return;
        }
        brokenFace = hit.getDirection();
        brokenLook = minecraft.player.getLookAngle();
        chipsLeft = config.directionalDebris().particleCount();
        // A full block makes 64 chips in grid order, so fewer are picked at random from all over it.
        chipShare = Math.min(1, chipsLeft / 64f);
    }

    /** Asks the game for the chips again until the chosen number has been made. */
    public void breakEnded(ClientLevel in, BlockPos pos, BlockState state) {
        if (repeating) {
            return;
        }
        repeating = true;
        for (int pass = 0; pass < 8 && brokenFace != null && chipShare >= 1 && chipsLeft > 0; pass++) {
            int before = chipsLeft;
            in.addDestroyBlockEffect(pos, state);
            if (chipsLeft == before) {
                break;
            }
        }
        repeating = false;
        brokenFace = null;
    }

    /** False to leave this particle out. */
    public boolean chip(Object particle) {
        if (brokenFace == null || !(particle instanceof TerrainParticle)) {
            return true;
        }
        if (chipsLeft <= 0 || chipShare < 1 && engine.random() >= chipShare) {
            return false;
        }
        chipsLeft--;
        MicroFxConfig.Debris look = config.directionalDebris();
        double low = Math.min(look.minSize(), look.maxSize()), high = Math.max(look.minSize(), look.maxSize());
        ((QuadParticleAccessor) particle).microfx$quadSize((float) (low + engine.random() * (high - low)) / 32);
        ParticleAccessor access = (ParticleAccessor) particle;
        velocity[0] = access.microfx$xd();
        velocity[1] = access.microfx$yd();
        velocity[2] = access.microfx$zd();
        DebrisBias.apply(velocity, brokenLook.x, brokenLook.y, brokenLook.z,
                brokenFace.getStepX(), brokenFace.getStepY(), brokenFace.getStepZ(),
                look.velocityBias());
        // Denser debris stays closer together.
        double spread = Math.max(0.2, 2 - look.density()) * look.speed();
        velocity[0] *= spread;
        velocity[1] *= spread;
        velocity[2] *= spread;
        access.microfx$xd(velocity[0]);
        access.microfx$yd(velocity[1]);
        access.microfx$zd(velocity[2]);
        return true;
    }
}
