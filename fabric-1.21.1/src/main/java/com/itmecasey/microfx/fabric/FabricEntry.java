package com.itmecasey.microfx.fabric;

import net.fabricmc.api.ModInitializer;

/** Runs on servers too, where the mod does nothing but its self test in dev builds. */
public final class FabricEntry implements ModInitializer {
    @Override
    public void onInitialize() {
        if (System.getenv("MOD_SELFTEST") != null) {
            try {
                Class.forName("com.itmecasey.microfx.dev.SelfTest").getMethod("install").invoke(null);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("MOD_SELFTEST is set but the self test is not in this build (run with -PdevTools)", e);
            }
        }
    }
}
