package dev.xdpxi.xdlib.api.v7.gui.backend;

import dev.xdpxi.xdlib.api.v7.gui.GuiText;
import dev.xdpxi.xdlib.api.v7.gui.spi.NativeWidget;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;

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
    if (widget.getX() != x) {
      widget.setX(x);
    }
    if (widget.getY() != y) {
      widget.setY(y);
    }
    if (widget.getWidth() != width) {
      widget.setWidth(width);
    }
    if (widget.getHeight() != height) {
      widget.setHeight(height);
    }
  }

  @Override
  public void setVisible(boolean visible) {
    MojCompat.setVisible(widget, visible);
  }

  @Override
  public void setActive(boolean active) {
    widget.active = active;
  }

  @Override
  public void setMessage(GuiText text) {
    if (text != lastMessage) {
      lastMessage = text;
      widget.setMessage(backend.toComponent(text));
    }
  }

  @Override
  public void setTooltip(GuiText text) {
    if (text != lastTooltip) {
      lastTooltip = text;
      widget.setTooltip(text == null ? null : Tooltip.create(backend.toComponent(text)));
    }
  }

  @Override
  public boolean isFocused() {
    return widget.isFocused();
  }

  @Override
  public void setFocused(boolean focused) {
    widget.setFocused(focused);
  }

  @Override
  public boolean isHovered() {
    return widget.isHovered();
  }
}
