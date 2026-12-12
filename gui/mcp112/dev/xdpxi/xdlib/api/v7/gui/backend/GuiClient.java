package dev.xdpxi.xdlib.api.v7.gui.backend;

import dev.xdpxi.xdlib.api.v7.gui.Gui;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Client only entry point: installs the GUI backend, the HUD render hook and the config screens. */
public final class GuiClient {
  private GuiClient() {}

  /** Installs the backend and the HUD hook. Call during pre-initialization on the client. */
  public static void init() {
    LegacyBackend backend = new LegacyBackend("forge");
    Gui.setBackend(backend);
    MinecraftForge.EVENT_BUS.register(new HudListener(backend));
  }

  /** Adds config screens to the mod list. Call after all mods have loaded. */
  public static void loadComplete() {
    ConfigScreenHook.registerAll();
  }

  /** Draws the HUD overlays once after the vanilla HUD. */
  public static final class HudListener {
    private final LegacyBackend backend;

    HudListener(LegacyBackend backend) {
      this.backend = backend;
    }

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Post event) {
      // The overlay event fires once for each HUD element. ALL fires once after the whole HUD.
      if (event.getType() == RenderGameOverlayEvent.ElementType.ALL) {
        backend.renderHud(event.getPartialTicks());
      }
    }
  }
}
