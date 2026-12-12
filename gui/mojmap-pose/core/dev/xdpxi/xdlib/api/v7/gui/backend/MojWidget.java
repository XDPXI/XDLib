package dev.xdpxi.xdlib.api.v7.gui.backend;

import dev.xdpxi.xdlib.api.v7.gui.GuiText;
import dev.xdpxi.xdlib.api.v7.gui.spi.NativeWidget;
import net.minecraft.client.gui.components.AbstractWidget;

/** {@link NativeWidget} over a Mojang mapped {@code AbstractWidget}. */
class MojWidget implements NativeWidget {
  final MojmapBackend backend;
  final AbstractWidget widget;
  private GuiText lastMessage;
  private GuiText lastTooltip;

  MojWidget(MojmapBackend backend, AbstractWidget widget) {
    this.backend = backend;
    this.widget = widget;
  }

  @Override
  public Object handle() {
    return widget;
  }

  @Override
  public void setBounds(int x, int y, int width, int height) {
    MojCompat.setBounds(widget, x, y, width, height);
  }

  @Override
  public void setVisible(boolean visible) {
    widget.visible = visible;
  }

  @Override
  public void setActive(boolean active) {
    widget.active = active;
  }

  @Override
  public void setMessage(GuiText text) {
    if (text != lastMessage) {
      lastMessage = text;
      widget.setMessage(backend.toText(text));
    }
  }

  @Override
  public void setTooltip(GuiText text) {
    if (text != lastTooltip) {
      lastTooltip = text;
      MojCompat.setTooltip(widget, text == null ? null : backend.toText(text));
    }
  }

  @Override
  public boolean isFocused() {
    return widget.isFocused();
  }

  @Override
  public void setFocused(boolean focused) {
    MojCompat.setFocused(widget, focused);
  }

  @Override
  public boolean isHovered() {
    return MojCompat.isHovered(widget);
  }
}
