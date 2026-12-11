package dev.xdpxi.xdlib.api.v7.gui;

/**
 * Thrown when the GUI API is used where it cannot work: on a dedicated server, before the client
 * has started, or in a build without a backend for the running Minecraft version.
 */
public class GuiUnavailableException extends IllegalStateException {
  private static final long serialVersionUID = 1L;

  public GuiUnavailableException(String message) {
    super(message);
  }
}
