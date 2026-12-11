package dev.xdpxi.xdlib.api.v7.gui.backend;

import dev.xdpxi.xdlib.Constants;
import dev.xdpxi.xdlib.api.v7.gui.Gui;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Client only entry point: installs the GUI backend and the HUD render hook. */
@Mod.EventBusSubscriber(modid = Constants.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class GuiClient {
  private GuiClient() {}

  @SubscribeEvent
  public static void onLoadComplete(FMLLoadCompleteEvent event) {
    ConfigScreenHook.registerAll();
  }

  @SubscribeEvent
  public static void onClientSetup(FMLClientSetupEvent event) {
    MojmapBackend backend = new MojmapBackend("neoforge");
    Gui.setBackend(backend);
    NeoForge.EVENT_BUS.addListener(
        (RenderGuiEvent.Post e) -> backend.renderHud(e.getGuiGraphics(), e.getPartialTick()));
  }
}
