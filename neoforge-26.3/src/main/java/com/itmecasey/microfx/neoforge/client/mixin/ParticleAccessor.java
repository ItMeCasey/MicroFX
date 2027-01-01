package com.itmecasey.microfx.neoforge.client.mixin;

import net.minecraft.client.particle.Particle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** A particle's velocity has no public getters. */
@Mixin(Particle.class)
public interface ParticleAccessor {
    @Accessor("xd")
    double microfx$xd();

    @Accessor("yd")
    double microfx$yd();

    @Accessor("zd")
    double microfx$zd();

    @Accessor("xd")
    void microfx$xd(double value);

    @Accessor("yd")
    void microfx$yd(double value);

    @Accessor("zd")
    void microfx$zd(double value);
}
