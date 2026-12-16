package dev.xdpxi.xdlib.api.v7.dimension.worldgen;

import dev.xdpxi.xdlib.api.v7.dimension.DimensionException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** A parsed block id with optional state, such as {@code minecraft:oak_log[axis=y]}. */
public final class BlockSpec {
  private static final Pattern P =
      Pattern.compile("^(?:([a-z0-9_.-]+):)?([a-z0-9_./-]+)(?:\\[([a-z0-9_=,]*)\\])?$");

  public final String name;
  public final Map<String, String> properties;

  private BlockSpec(String name, Map<String, String> properties) {
    this.name = name;
    this.properties = properties;
  }

  public static BlockSpec parse(String text) {
    if (text == null) throw new DimensionException("Block id is null");
    Matcher m = P.matcher(text.trim());
    if (!m.matches()) throw new DimensionException("Invalid block '" + text + "'");
    String ns = m.group(1) == null ? "minecraft" : m.group(1);
    Map<String, String> props = new LinkedHashMap<>();
    if (m.group(3) != null && !m.group(3).isEmpty()) {
      for (String kv : m.group(3).split(",")) {
        int i = kv.indexOf('=');
        if (i <= 0 || i == kv.length() - 1)
          throw new DimensionException("Invalid block state in '" + text + "'");
        props.put(kv.substring(0, i), kv.substring(i + 1));
      }
    }
    return new BlockSpec(ns + ":" + m.group(2), props);
  }

  public static boolean isValid(String text) {
    try {
      parse(text);
      return true;
    } catch (DimensionException e) {
      return false;
    }
  }

  /** Minecraft block state JSON: {@code {"Name": ..., "Properties": {...}}}. */
  public Map<String, Object> toJson() {
    Map<String, Object> o = new LinkedHashMap<>();
    o.put("Name", name);
    if (!properties.isEmpty()) o.put("Properties", new LinkedHashMap<String, Object>(properties));
    return o;
  }

  public boolean isAir() {
    return name.equals("minecraft:air")
        || name.equals("minecraft:cave_air")
        || name.equals("minecraft:void_air");
  }

  /** Canonical text form, usable with platform block data parsers. */
  @Override
  public String toString() {
    if (properties.isEmpty()) return name;
    StringBuilder sb = new StringBuilder(name).append('[');
    boolean first = true;
    for (Map.Entry<String, String> e : properties.entrySet()) {
      if (!first) sb.append(',');
      sb.append(e.getKey()).append('=').append(e.getValue());
      first = false;
    }
    return sb.append(']').toString();
  }

  @Override
  public boolean equals(Object o) {
    return o instanceof BlockSpec && toString().equals(o.toString());
  }

  @Override
  public int hashCode() {
    return toString().hashCode();
  }
}
