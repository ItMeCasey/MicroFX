package com.itmecasey.microfx.client;

import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

/** What differs from 26.4: one pipeline provider per layer, and fluid states say whether they fall. */
final class VersionCompat {
    private VersionCompat() {
    }

    /** The start of a render type drawn with vanilla's translucent particle pipeline. */
    static RenderSetup.RenderSetupBuilder particleSetup() {
        return RenderSetup.builder(SingleQuadParticle.Layer.TRANSLUCENT.pipelineProvider());
    }

    /** Still or flowing water. */
    static boolean isWater(FluidState fluid) {
        return fluid.is(Fluids.WATER);
    }

    static boolean isFalling(FluidState fluid) {
        return fluid.isFalling();
    }
}
