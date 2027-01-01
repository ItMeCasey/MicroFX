package com.itmecasey.microfx.neoforge.client;

import com.itmecasey.barelycore.api.client.BarelyCoreClient;
import com.itmecasey.microfx.ModInfo;
import com.itmecasey.microfx.script.KubeJsBridge;
import com.itmecasey.microfx.script.ModJsBridge;
import com.itmecasey.microfx.script.ScriptState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = ModInfo.ID, dist = Dist.CLIENT)
public final class MicroFxClient {
    public MicroFxClient(IEventBus modBus) {
        NativeConfig config = new NativeConfig();
        FxRuntime runtime = new FxRuntime(config);
        FxRuntime.instance = runtime;
        FxRenderer renderer = new FxRenderer(runtime);

        ScriptState.liveSource(runtime::liveParticles);
        ItemAuras items = new ItemAuras();
        ScriptState.readSources(config::configured, items::styleName);
        ModJsBridge.install();
        KubeJsBridge.install(FMLPaths.GAMEDIR.get());

        BarelyCoreClient.configScreen(ModInfo.ID);
        BarelyCoreClient.tick(runtime::tick);
        BarelyCoreClient.clientLeave(runtime::leave);
        // core-bypass: Core has no world rendering hook, and only this mod needs one
        NeoForge.EVENT_BUS.addListener(ExtractLevelRenderStateEvent.class, renderer::extract);
        // core-bypass: Core has no world rendering hook, and only this mod needs one
        NeoForge.EVENT_BUS.addListener(SubmitCustomGeometryEvent.class, renderer::submit);
        // core-bypass: Core has no first-person hand hook, and only this mod needs one
        NeoForge.EVENT_BUS.addListener(RenderHandEvent.class, renderer::hand);
    }
}
