package com.itmecasey.microfx.client;

import com.itmecasey.barelycore.api.client.BarelyCoreClient;
import com.itmecasey.microfx.ModInfo;
import com.itmecasey.microfx.script.KubeJsBridge;
import com.itmecasey.microfx.script.ModJsBridge;
import com.itmecasey.microfx.script.ScriptState;

import java.nio.file.Path;

/** The client setup every loader shares. */
public final class MicroFxSetup {
    private MicroFxSetup() {
    }

    /** Call once from the client entry point, then give the returned renderer the loader's world render hook. */
    public static FxRenderer start(Path gameDir) {
        NativeConfig config = new NativeConfig();
        FxRuntime runtime = new FxRuntime(config);
        FxRuntime.instance = runtime;

        ScriptState.liveSource(runtime::liveParticles);
        ItemAuras items = new ItemAuras();
        ScriptState.readSources(config::configured, items::styleName);
        ModJsBridge.install();
        KubeJsBridge.install(gameDir);

        BarelyCoreClient.configScreen(ModInfo.ID);
        BarelyCoreClient.tick(runtime::tick);
        BarelyCoreClient.clientLeave(runtime::leave);
        FxRenderer.instance = new FxRenderer(runtime);
        return FxRenderer.instance;
    }
}
