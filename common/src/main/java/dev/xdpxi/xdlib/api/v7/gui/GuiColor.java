package dev.xdpxi.xdlib.api.v7.gui;

/** ARGB colour helpers. Every colour in the GUI API is packed as {@code 0xAARRGGBB}. */
public final class GuiColor {
  public static final int WHITE = 0xFFFFFFFF;
  public static final int BLACK = 0xFF000000;
  public static final int GRAY = 0xFFAAAAAA;
  public static final int DARK_GRAY = 0xFF555555;
  public static final int RED = 0xFFFF5555;
  public static final int GREEN = 0xFF55FF55;
  public static final int BLUE = 0xFF5555FF;
  public static final int YELLOW = 0xFFFFFF55;
  public static final int GOLD = 0xFFFFAA00;
  public static final int AQUA = 0xFF55FFFF;

  /** Colour vanilla uses for dark screen overlays. */
  public static final int SHADE = 0xC0101010;

  private GuiColor() {}

  public static int argb(int a, int r, int g, int b) {
    return (a & 0xFF) << 24 | (r & 0xFF) << 16 | (g & 0xFF) << 8 | (b & 0xFF);
  }

  public static int rgb(int r, int g, int b) {
    return argb(255, r, g, b);
  }

  /** Applies an alpha (0-255) to an RGB or ARGB colour. */
  public static int withAlpha(int color, int alpha) {
    return (alpha & 0xFF) << 24 | (color & 0xFFFFFF);
  }

  /** Multiplies the alpha channel by {@code factor} (0.0-1.0). */
  public static int fade(int color, float factor) {
    int a = Math.round(((color >>> 24) & 0xFF) * Math.max(0f, Math.min(1f, factor)));
    return withAlpha(color, a);
  }
}
