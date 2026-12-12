package dev.xdpxi.xdlib.api.v7.gui.backend;

import dev.xdpxi.xdlib.Constants;
import dev.xdpxi.xdlib.api.v7.gui.Gui;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent;

/** Client only entry point: installs the GUI backend and the HUD render hook. */
@Mod.EventBusSubscriber(
    modid = Constants.MOD_ID,
    bus = Mod.EventBusSubscriber.Bus.MOD,
    value = Dist.CLIENT)
public final class GuiClient {
  private GuiClient() {}

  @SubscribeEvent
  public static void onLoadComplete(FMLLoadCompleteEvent event) {
    ConfigScreenHook.registerAll();
  }

  @SubscribeEvent
  public static void onClientSetup(FMLClientSetupEvent event) {
    LegacyBackend backend = new LegacyBackend("forge");
    Gui.setBackend(backend);
    // The overlay event fires once for each HUD element. ALL fires once after the whole HUD.
    MinecraftForge.EVENT_BUS.addListener(
        (RenderGameOverlayEvent.Post e) -> {
          if (e.getType() == RenderGameOverlayEvent.ElementType.ALL) {
            backend.renderHud(e.getMatrixStack(), e.getPartialTicks());
          }
        });
  }
}
