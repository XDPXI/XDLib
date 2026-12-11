package dev.xdpxi.xdlib.api.v7.gui.backend;

import dev.xdpxi.xdlib.Constants;
import dev.xdpxi.xdlib.api.v7.gui.Gui;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Client only entry point: installs the GUI backend and the HUD render hook. */
@Mod(value = Constants.MOD_ID, dist = Dist.CLIENT)
public final class GuiClient {
  public GuiClient(IEventBus modBus) {
    MojmapBackend backend = new MojmapBackend("neoforge");
    Gui.setBackend(backend);
    modBus.addListener((FMLLoadCompleteEvent event) -> ConfigScreenHook.registerAll());
    NeoForge.EVENT_BUS.addListener(
        (RenderGuiEvent.Post event) ->
            backend.renderHud(event.getGuiGraphics(), event.getPartialTick().getGameTimeDeltaPartialTick(true)));
  }
}
