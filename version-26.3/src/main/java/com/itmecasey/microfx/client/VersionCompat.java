package com.itmecasey.microfx.client;

import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.tags.FluidTags;
// core-bypass: reads vanilla water's falling state; Core's fluid classes are for registering new fluids
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;

/** What differs on 26.3: translucent particles have order-independent pipelines too. */
final class VersionCompat {
    private VersionCompat() {
    }

    /** The start of a render type drawn with vanilla's translucent particle pipeline. */
    static RenderSetup.RenderSetupBuilder particleSetup() {
        return RenderSetup.builder(SingleQuadParticle.Layer.TRANSLUCENT.pipeline())
                .setOitPipelines(SingleQuadParticle.Layer.TRANSLUCENT.oitPipelineSet());
    }

    /** Still or flowing water. */
    static boolean isWater(FluidState fluid) {
        return fluid.is(FluidTags.WATER);
    }

    static boolean isFalling(FluidState fluid) {
        // core-bypass: reads vanilla water's falling state; Core's fluid classes are for registering new fluids
        return fluid.getValue(FlowingFluid.FALLING);
    }
}
