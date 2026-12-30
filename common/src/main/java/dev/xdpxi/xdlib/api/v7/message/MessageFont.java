package dev.xdpxi.xdlib.api.v7.message;

import dev.xdpxi.xdlib.api.v7.gui.GuiId;

/**
 * Fonts that ship with XDLib. They fall back to the vanilla fonts for characters they do not have.
 * Minecraft 1.7.10 and 1.12.2 cannot load TrueType fonts and use the vanilla font.
 */
public enum MessageFont {
  ROBOTO("xdlib:roboto"),
  KALAM("xdlib:kalam"),
  ANTON("xdlib:anton");

  private final GuiId id;

  MessageFont(String id) {
    this.id = GuiId.of(id);
  }

  public GuiId id() {
    return id;
  }
}
