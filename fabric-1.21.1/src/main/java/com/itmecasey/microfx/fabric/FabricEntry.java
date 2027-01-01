package com.itmecasey.microfx.fabric;

import com.itmecasey.microfx.script.ModJsBridge;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;

/** Runs on servers too, where the mod does nothing but its self test in dev builds. */
public final class FabricEntry implements ModInitializer {
    @Override
    public void onInitialize() {
        // ModJS runs startup scripts from its client entry point, which comes after every main one.
        // core-bypass: Core has no side check at this stage
        if (FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) {
            ModJsBridge.install();
        }
        if (System.getenv("MOD_SELFTEST") != null) {
            try {
                Class.forName("com.itmecasey.microfx.dev.SelfTest").getMethod("install").invoke(null);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("MOD_SELFTEST is set but the self test is not in this build (run with -PdevTools)", e);
            }
        }
    }
}
