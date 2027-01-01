package com.itmecasey.microfx.forge;

import com.itmecasey.microfx.ModInfo;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;

/** Forge entry point for Minecraft 1.21.1. */
@Mod(ModInfo.ID)
public final class ForgeEntry {
    public ForgeEntry() {
        if (System.getenv("MOD_SELFTEST") != null) {
            try {
                Class.forName("com.itmecasey.microfx.dev.SelfTest").getMethod("install").invoke(null);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("MOD_SELFTEST is set but the self test is not in this build (run with -PdevTools)", e);
            }
        }
        // Its own class, so that a dedicated server never loads client classes.
        if (FMLEnvironment.dist == Dist.CLIENT) {
            ForgeClient.install();
        }
    }
}
