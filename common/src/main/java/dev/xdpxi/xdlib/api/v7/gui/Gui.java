package dev.xdpxi.xdlib.api.v7.gui;

import dev.xdpxi.xdlib.api.v7.gui.spi.GuiBackend;
import dev.xdpxi.xdlib.api.v7.gui.spi.ScreenController;
import java.util.function.Supplier;

/**
 * Entry point of the GUI API. It works on Fabric and NeoForge for every supported Minecraft
 * version with the same code.
 *
 * <pre>{@code
 * GuiScreen screen = Gui.createScreen().title(GuiText.literal("Example Screen")).build();
 * screen.add(Gui.button().text("Click Me").position(20, 20).size(100, 20)
 *     .onClick(b -> System.out.println("clicked")).build());
 * Gui.open(screen);
 * }</pre>
 *
 * <p>Everything here is client side. On a dedicated server {@link #isAvailable()} is false and the
 * other methods throw {@link GuiUnavailableException}.
 */
public final class Gui {
  private static volatile GuiBackend backend;

  private Gui() {}

  // ------------------------------------------------------------ backend

  /** Called by the loader entry point of the running version. Not for mods. */
  public static void setBackend(GuiBackend newBackend) {
    backend = newBackend;
    if (newBackend != null) {
      try {
        dev.xdpxi.xdlib.api.v7.gui.example.GuiExamples.installFromSystemProperty();
      } catch (RuntimeException e) {
        System.err.println("[XDLib] GUI demo failed to install: " + e);
      }
    }
  }

  /** Whether a backend is installed, which means a client with a supported version is running. */
  public static boolean isAvailable() {
    return backend != null;
  }

  /** The installed backend. */
  public static GuiBackend backend() {
    GuiBackend b = backend;
    if (b == null) {
      throw new GuiUnavailableException(
          "XDLib GUI backend is not installed. The GUI API only works on a client with XDLib loaded.");
    }
    return b;
  }

  public static boolean supports(GuiFeature feature) {
    return isAvailable() && backend.features().contains(feature);
  }

  /** Minecraft version of the running backend, for example {@code 1.21.1}. */
  public static String minecraftVersion() {
    return backend().minecraftVersion();
  }

  // ------------------------------------------------------------ screens

  /** Starts building a screen. */
  public static GuiScreen.Builder createScreen() {
    return GuiScreen.builder();
  }

  /** Opens the screen, replacing the current one. Safe to call from any thread. */
  public static void open(GuiScreen screen) {
    backend().open(screen);
  }

  /** Closes the current screen if it is open. */
  public static void close() {
    backend().closeCurrent();
  }

  /** The API screen now shown, or {@code null} when another screen or none is shown. */
  public static GuiScreen current() {
    ScreenController c = backend().currentController();
    return c instanceof GuiScreen ? (GuiScreen) c : null;
  }

  /** The native Minecraft screen now shown, or {@code null}. Cast to your version's class. */
  @SuppressWarnings("unchecked")
  public static <T> T currentNative() {
    return (T) backend().currentNativeScreen();
  }

  // ------------------------------------------------------------ components

  public static GuiButton.Builder button() {
    return new GuiButton.Builder(new GuiButton());
  }

  public static GuiTextField.Builder textField() {
    return new GuiTextField.Builder(new GuiTextField());
  }

  public static GuiLabel.Builder label() {
    return new GuiLabel.Builder(new GuiLabel());
  }

  public static GuiImage.Builder image() {
    return new GuiImage.Builder(new GuiImage());
  }

  public static GuiItem.Builder item() {
    return new GuiItem.Builder(new GuiItem());
  }

  public static GuiContainer.Builder container() {
    return new GuiContainer.Builder(new GuiContainer());
  }

  public static GuiScrollPanel.Builder scrollPanel() {
    return new GuiScrollPanel.Builder(new GuiScrollPanel());
  }

  public static GuiCustom.Builder custom() {
    return new GuiCustom.Builder(new GuiCustom());
  }

  /**
   * Wraps a native widget made by the factory. The factory runs every time the screen builds.
   */
  public static GuiNativeWidget.Builder nativeWidget(Supplier<Object> factory) {
    return new GuiNativeWidget.Builder(new GuiNativeWidget(), factory);
  }
}
