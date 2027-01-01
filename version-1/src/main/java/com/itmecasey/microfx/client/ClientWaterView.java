package com.itmecasey.microfx.client;

import com.itmecasey.microfx.core.effect.WaterView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.tags.FluidTags;
// core-bypass: reads vanilla water's falling state; Core's fluid classes are for registering new fluids
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;

import java.util.function.Predicate;

final class ClientWaterView implements WaterView {
    private static final Predicate<BlockState> WATER = state -> state.is(Blocks.WATER);
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

    private static ClientLevel level() {
        return Minecraft.getInstance().level;
    }

    @Override
    public boolean sectionMayHaveWater(int x, int y, int z) {
        ClientLevel level = level();
        if (y < level.getMinBuildHeight() || y >= level.getMaxBuildHeight()) {
            return false;
        }
        if (!level.hasChunk(x >> 4, z >> 4)) {
            return false;
        }
        LevelChunk chunk = level.getChunk(x >> 4, z >> 4);
        LevelChunkSection section = chunk.getSection(level.getSectionIndex(y));
        return !section.hasOnlyAir() && section.maybeHas(WATER);
    }

    @Override
    public boolean isSurfaceWater(int x, int y, int z) {
        BlockState state = level().getBlockState(pos.set(x, y, z));
        if (!state.is(Blocks.WATER) || !state.getFluidState().isSource()) {
            return false;
        }
        BlockState above = level().getBlockState(pos.set(x, y + 1, z));
        return above.getFluidState().isEmpty() && !above.isCollisionShapeFullBlock(level(), pos);
    }

    @Override
    public boolean isFallBase(int x, int y, int z) {
        FluidState fluid = level().getFluidState(pos.set(x, y, z));
        if (!fluid.is(FluidTags.WATER) || fluid.isSource()
                // core-bypass: reads vanilla water's falling state; Core's fluid classes are for registering new fluids
                || !fluid.getValue(FlowingFluid.FALLING)) {
            return false;
        }
        BlockState below = level().getBlockState(pos.set(x, y - 1, z));
        return below.getFluidState().isSource() || below.isCollisionShapeFullBlock(level(), pos);
    }

    @Override
    public boolean isSolid(int x, int y, int z) {
        BlockState state = level().getBlockState(pos.set(x, y, z));
        return !state.getFluidState().is(FluidTags.WATER) && state.isCollisionShapeFullBlock(level(), pos);
    }

    @Override
    public double surfaceHeight(int x, int y, int z) {
        pos.set(x, y, z);
        return level().getBlockState(pos).getFluidState().getHeight(level(), pos);
    }
}
