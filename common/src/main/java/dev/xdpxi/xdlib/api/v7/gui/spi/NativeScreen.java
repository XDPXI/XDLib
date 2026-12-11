package dev.xdpxi.xdlib.api.v7.gui.spi;

/** The native screen that hosts a {@code GuiScreen}. */
public interface NativeScreen {
  /** The native {@code Screen} object. */
  Object handle();

  void addWidget(NativeWidget widget);

  void removeWidget(NativeWidget widget);

  /** Width in GUI pixels. */
  int width();

  /** Height in GUI pixels. */
  int height();

  /** Clears the native widgets and calls the controller's init again, like a resize. */
  void rebuild();

  /** Closes the screen like pressing Escape would. */
  void close();
}
