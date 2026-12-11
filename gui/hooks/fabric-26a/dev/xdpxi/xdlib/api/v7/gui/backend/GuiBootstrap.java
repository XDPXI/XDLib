package dev.xdpxi.xdlib.api.v7.gui.backend;

import dev.xdpxi.xdlib.api.v7.gui.Gui;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.resources.Identifier;

/** Fabric client hook: installs the GUI backend and draws overlays after the vanilla HUD. */
public final class GuiBootstrap {
  private GuiBootstrap() {}

  public static void init() {
    MojmapBackend backend = new MojmapBackend("fabric");
    Gui.setBackend(backend);
    HudElementRegistry.addLast(
        Identifier.fromNamespaceAndPath("xdlib", "gui_overlays"),
        (graphics, deltaTracker) -> backend.renderHud(graphics, deltaTracker.getGameTimeDeltaPartialTick(false)));
  }
}
