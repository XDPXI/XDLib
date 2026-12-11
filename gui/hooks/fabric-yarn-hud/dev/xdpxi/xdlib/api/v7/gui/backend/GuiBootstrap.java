package dev.xdpxi.xdlib.api.v7.gui.backend;

import dev.xdpxi.xdlib.api.v7.gui.Gui;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.util.Identifier;

/** Fabric client hook: installs the GUI backend and draws overlays after the vanilla HUD. */
public final class GuiBootstrap {
  private GuiBootstrap() {}

  public static void init() {
    YarnBackend backend = new YarnBackend("fabric");
    Gui.setBackend(backend);
    HudElementRegistry.addLast(
        Identifier.of("xdlib", "gui_overlays"),
        (context, tickCounter) -> backend.renderHud(context, tickCounter.getTickProgress(false)));
  }
}
