package dev.xdpxi.xdlib.api.v7.gui;

/** Optional capabilities. A backend reports which it supports through {@link Gui#supports}. */
public enum GuiFeature {
  /** Widgets get native hover tooltips with vanilla delay. When absent, the API draws them. */
  NATIVE_TOOLTIPS,
  /** The GUI sprite atlas (Minecraft 1.20.2 and later). */
  SPRITE_ATLAS,
  /** Native placeholder text in text fields. */
  TEXT_FIELD_HINT,
  /** {@link GuiRenderer#playerPreview}. */
  PLAYER_PREVIEW,
  /** Vanilla blurred menu background (Minecraft 1.21 and later). */
  BLUR_BACKGROUND
}
