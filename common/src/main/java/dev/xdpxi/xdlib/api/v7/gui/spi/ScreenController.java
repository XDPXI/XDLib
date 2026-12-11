package dev.xdpxi.xdlib.api.v7.gui.spi;

import dev.xdpxi.xdlib.api.v7.gui.GuiBackground;
import dev.xdpxi.xdlib.api.v7.gui.GuiRenderer;
import dev.xdpxi.xdlib.api.v7.gui.GuiText;

/**
 * Receives events from the native host screen. Implemented by {@code GuiScreen}. Backends call
 * these methods, user code does not.
 */
public interface ScreenController {
  GuiText title();

  /** The controller to open again when this screen closes, or {@code null}. */
  default ScreenController parent() {
    return null;
  }

  /**
   * A native Minecraft screen to show again when this screen closes, or {@code null}. It has
   * priority over {@link #parent()}. A mod menu passes its own screen this way.
   */
  default Object nativeParent() {
    return null;
  }

  boolean pausesGame();

  boolean closesOnEscape();

  GuiBackground background();

  /** Called when the native screen builds its widgets (open and every resize). */
  void init(NativeScreen host, int width, int height);

  void renderBackground(GuiRenderer renderer, int mouseX, int mouseY, float partialTick);

  /** Called after the native widgets are drawn. */
  void render(GuiRenderer renderer, int mouseX, int mouseY, float partialTick);

  void tick();

  /** Called when the native screen is removed. */
  void removed();

  boolean keyPressed(int key, int scancode, int modifiers);

  boolean keyReleased(int key, int scancode, int modifiers);

  boolean charTyped(int codePoint, int modifiers);

  boolean mouseClicked(double x, double y, int button);

  boolean mouseReleased(double x, double y, int button);

  boolean mouseDragged(double x, double y, int button, double dx, double dy);

  boolean mouseScrolled(double x, double y, double horizontal, double vertical);

  void mouseMoved(double x, double y);
}
