package dev.xdpxi.xdlib.api.v7.gui.backend;

import dev.xdpxi.xdlib.api.v7.gui.Gui;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;

/** Fabric client hook: installs the GUI backend and draws overlays after the vanilla HUD. */
public final class GuiBootstrap {
  private GuiBootstrap() {}

  public static void init() {
    YarnBackend backend = new YarnBackend("fabric");
    Gui.setBackend(backend);
    HudRenderCallback.EVENT.register(
        (context, tickCounter) -> backend.renderHud(context, tickCounter.getTickDelta(false)));
  }
}
