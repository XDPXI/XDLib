package dev.xdpxi.xdlib.api.v7.gui.spi;

import dev.xdpxi.xdlib.api.v7.gui.GuiFeature;
import dev.xdpxi.xdlib.api.v7.gui.GuiId;
import dev.xdpxi.xdlib.api.v7.gui.GuiText;
import java.util.Set;

/**
 * Version and loader specific half of the GUI API. One implementation exists per Minecraft era. It
 * registers itself with {@code Gui.setBackend} during client start.
 */
public interface GuiBackend {
  /** Backend id, for example {@code mojmap-1.21.1}. */
  String name();

  /** Minecraft version the backend was built for. */
  String minecraftVersion();

  /** {@code fabric} or {@code neoforge}. */
  String loader();

  Set<GuiFeature> features();

  /**
   * Opens a native host screen for the controller, replacing the current screen. Runs on the render
   * thread: when called from another thread the backend queues it. The host calls {@link
   * ScreenController#init} once it exists.
   */
  void open(ScreenController controller);

  /**
   * Creates the native host screen for the controller without opening it. A mod menu asks for the
   * object and opens it. Runs on the render thread.
   */
  Object createNativeScreen(ScreenController controller);

  /** Closes the current screen. */
  void closeCurrent();

  /** The native screen now shown, or {@code null}. */
  Object currentNativeScreen();

  /** The controller of the current screen if it is hosted by this API, or {@code null}. */
  ScreenController currentController();

  NativeWidget createButton(GuiText message, int x, int y, int width, int height, Runnable onPress);

  NativeTextField createTextField(GuiText narration, int x, int y, int width, int height);

  /** Adapts any native widget object to {@link NativeWidget}. */
  NativeWidget wrap(Object nativeWidget);

  /** Width of the GUI in scaled pixels, 0 when no window exists. */
  int guiWidth();

  int guiHeight();

  double guiScale();

  /** Whether the player hid the HUD with F1. */
  boolean isHudHidden();

  /** Whether the debug overlay is open. */
  boolean isDebugOverlayOpen();

  /** Whether any screen is open. */
  boolean isScreenOpen();

  /** Converts text to the native component. */
  Object toNativeText(GuiText text);

  /** Width of text in GUI pixels. Used for layout before a renderer exists. */
  int textWidth(GuiText text);

  int lineHeight();

  /** Plays a sound of the UI category by its sound event id. */
  default void playSound(GuiId id, float volume, float pitch) {}

  /** An object that changes when the client connects to another server, or {@code null}. */
  default Object connection() {
    return null;
  }

  /** Whether the game is paused. */
  default boolean isPaused() {
    return false;
  }

  /** The text as the player reads it, with translations resolved and without style. */
  default String plainText(GuiText text) {
    return text.plain();
  }
}
