package dev.xdpxi.xdlib.api.v7.gui.backend;

import dev.xdpxi.xdlib.api.v7.gui.GuiText;
import dev.xdpxi.xdlib.api.v7.gui.spi.NativeWidget;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ClickableWidget;

/** {@link NativeWidget} over a Yarn mapped {@code ClickableWidget}. */
class YarnWidget implements NativeWidget {
  final YarnBackend backend;
  final ClickableWidget widget;
  private GuiText lastMessage;
  private GuiText lastTooltip;

  YarnWidget(YarnBackend backend, ClickableWidget widget) {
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
      YarnCompat.setHeight(widget, height);
    }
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
      widget.setTooltip(text == null ? null : Tooltip.of(backend.toText(text)));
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
