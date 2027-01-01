package com.itmecasey.microfx.neoforge.client.mixin;

import net.minecraft.client.particle.SingleQuadParticle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Break chips have no size setter that takes an exact value. */
@Mixin(SingleQuadParticle.class)
public interface QuadParticleAccessor {
    @Accessor("quadSize")
    void microfx$quadSize(float half);
}
