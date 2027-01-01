package com.itmecasey.microfx.neoforge.client;

import com.itmecasey.microfx.core.effect.CaveView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LightLayer;

final class ClientCaveView implements CaveView {
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

    @Override
    public boolean isCaveAir(int x, int y, int z) {
        ClientLevel level = Minecraft.getInstance().level;
        pos.set(x, y, z);
        // A dimension without skylight has no sky to be cut off from, so it counts only where it has a roof.
        return level.hasChunk(x >> 4, z >> 4) && level.getBlockState(pos).isAir()
                && level.getBrightness(LightLayer.SKY, pos) == 0 && level.dimensionType().hasSkyLight();
    }
}
