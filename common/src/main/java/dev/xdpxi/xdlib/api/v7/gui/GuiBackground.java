package dev.xdpxi.xdlib.api.v7.gui;

/** How a {@link GuiScreen} draws the area behind its components. */
public enum GuiBackground {
  /** Whatever vanilla draws for a normal screen (dirt, blur or darkened world). */
  DEFAULT,
  /** The darkened world gradient, with no blur and no dirt. */
  TRANSPARENT,
  /** Nothing. The screen draws its own background in {@code onRenderBackground}. */
  NONE
}
