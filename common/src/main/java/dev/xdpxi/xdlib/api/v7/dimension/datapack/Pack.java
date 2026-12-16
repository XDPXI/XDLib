package dev.xdpxi.xdlib.api.v7.dimension.datapack;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** An in memory datapack: relative file paths mapped to bytes, plus warnings from generation. */
public final class Pack {
  public final Map<String, byte[]> files = new LinkedHashMap<>();
  public final List<String> warnings = new ArrayList<>();

  public void put(String path, String text) {
    files.put(path, text.getBytes(StandardCharsets.UTF_8));
  }

  public void put(String path, byte[] bytes) {
    files.put(path, bytes);
  }

  public String text(String path) {
    byte[] b = files.get(path);
    return b == null ? null : new String(b, StandardCharsets.UTF_8);
  }
}
