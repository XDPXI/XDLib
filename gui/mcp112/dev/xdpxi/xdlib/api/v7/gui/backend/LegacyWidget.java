package dev.xdpxi.xdlib.api.v7.gui.backend;

import dev.xdpxi.xdlib.api.v7.gui.GuiText;
import dev.xdpxi.xdlib.api.v7.gui.spi.NativeWidget;
import net.minecraft.client.Minecraft;

/**
 * Base of the widgets in Minecraft 1.12.2. The game has no widget tree, so {@code HostScreen} keeps
 * a list of these and forwards drawing and input to them.
 */
abstract class LegacyWidget implements NativeWidget {
  final LegacyBackend backend;
  boolean visible = true;
  boolean hovered;
  GuiText tooltip;

  LegacyWidget(LegacyBackend backend) {
    this.backend = backend;
  }

  abstract int x();

  abstract int y();

  abstract int width();

  abstract int height();

  /** Draws the widget and updates the hover state. */
  abstract void draw(Minecraft mc, int mouseX, int mouseY, float partialTicks);

  boolean mouseClicked(Minecraft mc, int mouseX, int mouseY, int button) {
    return false;
  }

  boolean keyTyped(char typedChar, int keyCode) {
    return false;
  }

  void tick() {}

  final boolean contains(int mouseX, int mouseY) {
    return visible
        && mouseX >= x()
        && mouseY >= y()
        && mouseX < x() + width()
        && mouseY < y() + height();
  }

  @Override
  public void setVisible(boolean visible) {
    this.visible = visible;
  }

  @Override
  public void setTooltip(GuiText text) {
    this.tooltip = text;
  }

  @Override
  public boolean isHovered() {
    return hovered;
  }
}
