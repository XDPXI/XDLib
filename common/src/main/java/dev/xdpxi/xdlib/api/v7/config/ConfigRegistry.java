package dev.xdpxi.xdlib.api.v7.config;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Remembers every config that {@link ConfigManager#load(Class)} loaded, grouped by mod id. A mod
 * menu uses it to show a config screen for each mod. A mod does not call it directly.
 */
public final class ConfigRegistry {
  /** One loaded config. */
  public static final class Entry {
    private final Config annotation;
    private final ConfigData instance;
    private final Path directory;

    Entry(Config annotation, ConfigData instance, Path directory) {
      this.annotation = annotation;
      this.instance = instance;
      this.directory = directory;
    }

    public String modId() {
      return ConfigRegistry.modIdOf(annotation);
    }

    public String name() {
      return annotation.name();
    }

    /** The live config object. The mod keeps reading its fields. */
    public ConfigData instance() {
      return instance;
    }

    public Path directory() {
      return directory;
    }
  }

  private static final Map<String, List<Entry>> BY_MOD = new LinkedHashMap<>();

  private ConfigRegistry() {}

  static synchronized void register(Config annotation, ConfigData instance, Path directory) {
    List<Entry> list = BY_MOD.computeIfAbsent(modIdOf(annotation), k -> new ArrayList<>());
    list.removeIf(e -> e.annotation.name().equals(annotation.name()));
    list.add(new Entry(annotation, instance, directory));
  }

  static String modIdOf(Config annotation) {
    return annotation.modId().isEmpty() ? annotation.name() : annotation.modId();
  }

  /** The ids of all mods that loaded a config. */
  public static synchronized List<String> modIds() {
    return new ArrayList<>(BY_MOD.keySet());
  }

  /** The configs of a mod, or an empty list. */
  public static synchronized List<Entry> configsOf(String modId) {
    List<Entry> list = BY_MOD.get(modId);
    return list == null ? Collections.emptyList() : new ArrayList<>(list);
  }
}
