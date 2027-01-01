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
import com.itmecasey.microfx.neoforge.client.mixin.ParticleAccessor;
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

    FxRuntime(MicroFxConfig config) {
        this.config = config;
        this.engine = new FxEngine(config, this);
        this.dust = new DustEffect(engine, config.groundDust());
        this.sparks = new SparkEffect(engine, config.redstoneSparks());
        this.foam = new FoamEffect(engine, config.waterFoam(), config.waterfallMist(), new ClientWaterView());
        this.modules = new ClientMicroEffect[] {dust, sparks, foam,
                new CaveDustEffect(engine, config.caveDust(), new ClientCaveView())};
    }

    public FxEngine engine() {
        return engine;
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
        return 0xD0000000 | (rgb == 0 ? 0x9C8F7A : rgb);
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
        brokenFace = null;
        Minecraft minecraft = Minecraft.getInstance();
        if (!engine.active() || !config.directionalDebris().enabled() || minecraft.player == null
                || !(minecraft.hitResult instanceof BlockHitResult hit) || !hit.getBlockPos().equals(pos)
                || !minecraft.options.keyAttack.isDown()
                || !engine.culler.visible(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                        config.directionalDebris().maxDistance(), 1.0)) {
            return;
        }
        brokenFace = hit.getDirection();
        brokenLook = minecraft.player.getLookAngle();
    }

    public void breakEnded() {
        brokenFace = null;
    }

    public void chip(Object particle) {
        if (brokenFace == null || !(particle instanceof TerrainParticle)) {
            return;
        }
        ParticleAccessor access = (ParticleAccessor) particle;
        velocity[0] = access.microfx$xd();
        velocity[1] = access.microfx$yd();
        velocity[2] = access.microfx$zd();
        DebrisBias.apply(velocity, brokenLook.x, brokenLook.y, brokenLook.z,
                brokenFace.getStepX(), brokenFace.getStepY(), brokenFace.getStepZ(),
                config.directionalDebris().velocityBias() * config.directionalDebris().intensity());
        access.microfx$xd(velocity[0]);
        access.microfx$yd(velocity[1]);
        access.microfx$zd(velocity[2]);
    }
}
