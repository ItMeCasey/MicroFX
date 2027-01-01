package com.itmecasey.microfx.neoforge.client.mixin;

import com.itmecasey.microfx.neoforge.client.FxRuntime;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** No event fires as a particle is added, and the break chips' velocity has to be turned right then. */
@Mixin(ParticleEngine.class)
abstract class ParticleEngineMixin {
    @Inject(method = "add", at = @At("HEAD"), cancellable = true)
    private void microfx$add(Particle particle, CallbackInfo info) {
        if (FxRuntime.instance != null && !FxRuntime.instance.chip(particle)) {
            info.cancel();
        }
    }
}
