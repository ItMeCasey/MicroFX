package com.itmecasey.microfx.neoforge;

import com.itmecasey.microfx.ModInfo;
import com.itmecasey.microfx.client.FxRenderer;
import com.itmecasey.microfx.client.MicroFxSetup;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = ModInfo.ID, dist = Dist.CLIENT)
public final class NeoForgeClient {
    public NeoForgeClient(IEventBus modBus) {
        FxRenderer renderer = MicroFxSetup.start(FMLPaths.GAMEDIR.get());
        // core-bypass: Core has no world rendering hook, and only this mod needs one
        NeoForge.EVENT_BUS.addListener(ExtractLevelRenderStateEvent.class, event -> renderer.extract(event.getLevel(),
                event.getCamera(), event.getFrustum(), event.getDeltaTracker().getGameTimeDeltaPartialTick(false)));
        // core-bypass: Core has no world rendering hook, and only this mod needs one
        NeoForge.EVENT_BUS.addListener(SubmitCustomGeometryEvent.class,
                event -> renderer.submit(event.getSubmitNodeCollector(), event.getPoseStack()));
        // core-bypass: Core has no first-person hand hook, and only this mod needs one
        NeoForge.EVENT_BUS.addListener(RenderHandEvent.class, event -> renderer.hand(event.getItemStack(), event.getHand(),
                event.getSwingProgress(), event.getEquipProgress(), event.getPartialTick(), event.getPoseStack(),
                event.getSubmitNodeCollector()));
    }
}
