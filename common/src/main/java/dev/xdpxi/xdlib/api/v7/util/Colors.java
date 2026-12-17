package dev.xdpxi.xdlib.api.v7.util;

import java.util.OptionalInt;

/** Colour string helpers. Colours are packed as {@code 0xRRGGBB}. */
public final class Colors {
  private Colors() {}

  /**
   * Parses {@code "#RRGGBB"} or {@code "RRGGBB"}. Surrounding whitespace is ignored.
   *
   * @return the packed colour, or empty when the text is null or not a 6-digit hex value
   */
  public static OptionalInt parseRgb(String text) {
    if (text == null) {
      return OptionalInt.empty();
    }
    String hex = text.trim();
    if (hex.startsWith("#")) {
      hex = hex.substring(1);
    }
    if (hex.length() != 6) {
      return OptionalInt.empty();
    }
    try {
      // Integer.parseInt accepts a leading sign, a colour must not
      if (!Character.isLetterOrDigit(hex.charAt(0))) {
        return OptionalInt.empty();
      }
      return OptionalInt.of(Integer.parseInt(hex, 16));
    } catch (NumberFormatException e) {
      return OptionalInt.empty();
    }
  }

  /** Red channel (0-255) of a packed colour. */
  public static int red(int rgb) {
    return (rgb >> 16) & 0xFF;
  }

  /** Green channel (0-255) of a packed colour. */
  public static int green(int rgb) {
    return (rgb >> 8) & 0xFF;
  }

  /** Blue channel (0-255) of a packed colour. */
  public static int blue(int rgb) {
    return rgb & 0xFF;
  }

  /** Formats a packed colour as {@code "#RRGGBB"}. */
  public static String toHex(int rgb) {
    return String.format("#%06X", rgb & 0xFFFFFF);
  }

  /**
   * Moves each colour channel of a pixel toward white. Works on ARGB and ABGR alike: the top byte
   * (alpha) is kept and the three colour bytes are treated the same.
   *
   * @param percent how far to move, 0 (no change) to 100 (white). Values outside are clamped.
   */
  public static int towardWhite(int pixel, int percent) {
    int p = Math.max(0, Math.min(100, percent));
    int out = pixel & 0xFF000000;
    for (int shift = 0; shift <= 16; shift += 8) {
      int c = (pixel >>> shift) & 0xFF;
      c += (255 - c) * p / 100;
      out |= c << shift;
    }
    return out;
  }
}
