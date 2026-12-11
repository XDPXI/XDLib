package dev.xdpxi.xdlib.api.v7.gui.spi;

import dev.xdpxi.xdlib.api.v7.gui.GuiText;

/** A native Minecraft widget ({@code AbstractWidget}/{@code ClickableWidget}) seen by the API. */
public interface NativeWidget {
  /** The native widget object. */
  Object handle();

  void setBounds(int x, int y, int width, int height);

  void setVisible(boolean visible);

  void setActive(boolean active);

  void setMessage(GuiText text);

  /** Sets a native tooltip. Only called when the backend reports native tooltip support. */
  void setTooltip(GuiText text);

  boolean isFocused();

  void setFocused(boolean focused);

  boolean isHovered();
}
