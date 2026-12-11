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
}
