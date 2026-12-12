package dev.xdpxi.xdlib.api.v7.gui.backend;

import dev.xdpxi.xdlib.Constants;
import dev.xdpxi.xdlib.api.v7.gui.Gui;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.common.MinecraftForge;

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
    MojmapBackend backend = new MojmapBackend("forge");
    Gui.setBackend(backend);
    MinecraftForge.EVENT_BUS.addListener(
        (RenderGuiEvent.Post e) -> backend.renderHud(e.getGuiGraphics(), e.getPartialTick()));
  }
}
