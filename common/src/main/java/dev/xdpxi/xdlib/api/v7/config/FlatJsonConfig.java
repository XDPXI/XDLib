package dev.xdpxi.xdlib.api.v7.config;

import dev.xdpxi.xdlib.api.v7.Log;
import dev.xdpxi.xdlib.api.v7.util.Colors;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.OptionalInt;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Read-only, dependency-free reader for flat JSON config files (string, number and boolean values).
 * It is meant for code that runs before a JSON library or the mod loader is available, such as an
 * early loading screen.
 *
 * <p>Nested objects and arrays are not supported, their inner key/value pairs are read as if they
 * were top-level. A missing file, an unreadable file or a missing key never throws: getters return
 * the given default.
 */
public final class FlatJsonConfig {
  private static final Log LOG = Log.create("xdlib");
  // Key, then a quoted string, a number, or a boolean.
  private static final Pattern ENTRY =
      Pattern.compile("\"([^\"]+)\"\\s*:\\s*(\"((?:[^\"\\\\]|\\\\.)*)\"|true|false|-?[0-9.]+)");

  private final Map<String, String> values;

  private FlatJsonConfig(Map<String, String> values) {
    this.values = values;
  }

  /** A config with no values. Every getter returns its default. */
  public static FlatJsonConfig empty() {
    return new FlatJsonConfig(Collections.emptyMap());
  }

  /**
   * Reads a file. A missing or unreadable file gives an empty config (an unreadable one is logged).
   */
  public static FlatJsonConfig read(Path file) {
    if (file == null || !Files.isRegularFile(file)) {
      return empty();
    }
    try {
      return parse(new String(Files.readAllBytes(file), StandardCharsets.UTF_8));
    } catch (IOException | RuntimeException e) {
      LOG.warn("Could not read {}. Default settings are used.", file, e);
      return empty();
    }
  }

  /** Parses JSON text. */
  public static FlatJsonConfig parse(String json) {
    Map<String, String> map = new HashMap<>();
    if (json != null) {
      Matcher m = ENTRY.matcher(json);
      while (m.find()) {
        map.put(m.group(1), m.group(3) != null ? unescape(m.group(3)) : m.group(2));
      }
    }
    return new FlatJsonConfig(map);
  }

  private static String unescape(String s) {
    if (s.indexOf('\\') < 0) {
      return s;
    }
    StringBuilder out = new StringBuilder(s.length());
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if (c != '\\' || i + 1 >= s.length()) {
        out.append(c);
        continue;
      }
      char n = s.charAt(++i);
      switch (n) {
        case 'n':
          out.append('\n');
          break;
        case 't':
          out.append('\t');
          break;
        case 'r':
          out.append('\r');
          break;
        case 'u':
          if (i + 4 < s.length()) {
            try {
              out.append((char) Integer.parseInt(s.substring(i + 1, i + 5), 16));
              i += 4;
              break;
            } catch (NumberFormatException ignored) {
              // fall through and keep the text as is
            }
          }
          out.append("\\u");
          break;
        default:
          out.append(n); // \" \\ \/ and unknown escapes
      }
    }
    return out.toString();
  }

  public boolean has(String key) {
    return values.containsKey(key);
  }

  public String getString(String key, String def) {
    String v = values.get(key);
    return v == null ? def : v;
  }

  /** Like {@link #getString} but a blank value also gives the default. */
  public String getNonBlankString(String key, String def) {
    String v = values.get(key);
    return v == null || v.trim().isEmpty() ? def : v;
  }

  public boolean getBoolean(String key, boolean def) {
    String v = values.get(key);
    return v == null ? def : Boolean.parseBoolean(v);
  }

  public int getInt(String key, int def) {
    String v = values.get(key);
    if (v == null) {
      return def;
    }
    try {
      return Integer.parseInt(v.trim());
    } catch (NumberFormatException e) {
      return def;
    }
  }

  public double getDouble(String key, double def) {
    String v = values.get(key);
    if (v == null) {
      return def;
    }
    try {
      return Double.parseDouble(v.trim());
    } catch (NumberFormatException e) {
      return def;
    }
  }

  /**
   * Reads a {@code "#RRGGBB"} / {@code "RRGGBB"} value as a packed colour. Empty if missing or
   * invalid.
   */
  public OptionalInt getRgb(String key) {
    return Colors.parseRgb(values.get(key));
  }
}
