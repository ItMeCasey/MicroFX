package com.itmecasey.microfx.neoforge.client.mixin;

import com.itmecasey.microfx.neoforge.client.FxRuntime;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * sendBlockUpdated: no client event reports a block state change.
 * addDestroyBlockEffect: no event surrounds the break chips; NeoForge's per-block extension would replace them.
 */
@Mixin(ClientLevel.class)
abstract class ClientLevelMixin {
    @Inject(method = "sendBlockUpdated", at = @At("TAIL"))
    private void microfx$changed(BlockPos pos, BlockState before, BlockState after, int flags, CallbackInfo info) {
        if (FxRuntime.instance != null) {
            FxRuntime.instance.blockChanged((ClientLevel) (Object) this, pos, before, after);
        }
    }

    @Inject(method = "addDestroyBlockEffect", at = @At("HEAD"))
    private void microfx$breakStart(BlockPos pos, BlockState state, CallbackInfo info) {
        if (FxRuntime.instance != null) {
            FxRuntime.instance.breakStarted(pos);
        }
    }

    @Inject(method = "addDestroyBlockEffect", at = @At("RETURN"))
    private void microfx$breakEnd(BlockPos pos, BlockState state, CallbackInfo info) {
        if (FxRuntime.instance != null) {
            FxRuntime.instance.breakEnded((ClientLevel) (Object) this, pos, state);
        }
    }
}
