package dev.xdpxi.xdlib.api.v7.config;

import static dev.xdpxi.xdlib.Common.log;

import dev.xdpxi.xdlib.api.v7.util.Json;
import java.io.*;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

public class ConfigManager {

  private static final String CONFIG_DIR = "config";

  /**
   * Loads a config from disk into a new instance of the given class. If no file exists, saves
   * defaults and returns the default instance. Fields missing from the file keep their default
   * values.
   *
   * <p>Supported field types: boolean, int, long, float, double, String, List
   */
  public static <T extends ConfigData> T load(Class<T> clazz) throws IOException {
    return load(clazz, Paths.get(CONFIG_DIR));
  }

  /** Like {@link #load(Class)}, but reads from and writes to the given directory. */
  public static <T extends ConfigData> T load(Class<T> clazz, Path configDir) throws IOException {
    Config annotation = requireAnnotation(clazz);
    String modId = annotation.name();
    File configFile = getConfigFile(configDir, annotation);

    T instance = newInstance(clazz);
    ConfigRegistry.register(annotation, instance, configDir);

    if (!configFile.exists()) {
      save(instance, configDir);
      return instance;
    }

    Map<String, Object> data;
    try {
      data = readData(configFile, annotation.format());
    } catch (IOException e) {
      log.error("[XDLib] - Failed to read config '{}', using defaults", modId);
      return instance;
    }

    if (data == null || data.isEmpty()) {
      return instance;
    }

    for (Field field : declaredConfigFields(clazz)) {
      Object raw = data.get(field.getName());
      if (raw == null) continue;
      try {
        applyField(instance, field, raw);
      } catch (Exception e) {
        log.warn(
            "[XDLib] - Config '{}': could not load field '{}', keeping default",
            modId,
            field.getName());
      }
    }

    log.debug("[XDLib] - Loaded config '{}'", modId);
    return instance;
  }

  /**
   * Saves the config instance to config/name.yml (or .json, see {@link Config#format()})
   * atomically. For YAML, comments from @Comment are written as # lines above each field.
   */
  public static <T extends ConfigData> void save(T config) throws IOException {
    save(config, Paths.get(CONFIG_DIR));
  }

  /** Like {@link #save(ConfigData)}, but writes to the given directory. */
  public static <T extends ConfigData> void save(T config, Path configDir) throws IOException {
    Class<?> clazz = config.getClass();
    Config annotation = requireAnnotation(clazz);
    String modId = annotation.name();
    File configFile = getConfigFile(configDir, annotation);

    String text =
        annotation.format() == ConfigFormat.JSON
            ? renderJson(config, clazz)
            : renderYaml(config, clazz);

    File tempFile = new File(configFile.getParent(), configFile.getName() + ".tmp");
    try (java.io.Writer writer =
        new OutputStreamWriter(new FileOutputStream(tempFile), StandardCharsets.UTF_8)) {
      writer.write(text);
    } catch (IOException e) {
      if (tempFile.exists()) tempFile.delete();
      throw new IOException("Failed to write config '" + modId + "'", e);
    }

    try {
      Files.move(
          tempFile.toPath(),
          configFile.toPath(),
          StandardCopyOption.REPLACE_EXISTING,
          StandardCopyOption.ATOMIC_MOVE);
    } catch (IOException e) {
      if (tempFile.exists()) tempFile.delete();
      throw new IOException("Failed to save config '" + modId + "'", e);
    }

    log.debug("[XDLib] - Saved config '{}'", modId);
  }

  // -------------------------------------------------------------------------

  /** Creates a config object that holds the default values of the class. */
  static <T> T newDefaults(Class<T> clazz) throws IOException {
    return newInstance(clazz);
  }

  /** Returns the fields of a config class in declaration order. */
  static List<Field> configFields(Class<?> clazz) {
    return declaredConfigFields(clazz);
  }

  private static Map<String, Object> readData(File file, ConfigFormat format) throws IOException {
    if (format == ConfigFormat.JSON) {
      String text = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
      try {
        return text.trim().isEmpty() ? null : Json.parseObject(text);
      } catch (IllegalArgumentException e) {
        throw new IOException("Invalid JSON: " + e.getMessage(), e);
      }
    }
    try (BufferedReader reader =
        new BufferedReader(
            new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
      return new Yaml(new SafeConstructor(new LoaderOptions())).load(reader);
    }
  }

  private static String renderYaml(Object config, Class<?> clazz) {
    StringBuilder yaml = new StringBuilder();
    for (Field field : declaredConfigFields(clazz)) {
      Comment comment = field.getAnnotation(Comment.class);
      if (comment != null) {
        for (String line : comment.value().split("\n", -1)) {
          yaml.append("# ").append(line).append("\n");
        }
      }

      Object value;
      try {
        value = field.get(config);
      } catch (IllegalAccessException e) {
        continue;
      }

      yaml.append(field.getName()).append(": ").append(serializeValue(value)).append("\n");
    }
    return yaml.toString();
  }

  private static String renderJson(Object config, Class<?> clazz) {
    Map<String, Object> map = new LinkedHashMap<>();
    for (Field field : declaredConfigFields(clazz)) {
      try {
        map.put(field.getName(), field.get(config));
      } catch (IllegalAccessException e) {
        // Skip fields that cannot be read, as the YAML writer does.
      }
    }
    return Json.write(map) + "\n";
  }

  private static void applyField(Object instance, Field field, Object raw)
      throws IllegalAccessException {
    Class<?> type = field.getType();
    if (type == boolean.class || type == Boolean.class) {
      field.set(
          instance,
          raw instanceof Boolean ? (Boolean) raw : Boolean.parseBoolean(String.valueOf(raw)));
    } else if (type == int.class || type == Integer.class) {
      field.set(
          instance,
          raw instanceof Number
              ? ((Number) raw).intValue()
              : Integer.parseInt(String.valueOf(raw)));
    } else if (type == long.class || type == Long.class) {
      field.set(
          instance,
          raw instanceof Number ? ((Number) raw).longValue() : Long.parseLong(String.valueOf(raw)));
    } else if (type == float.class || type == Float.class) {
      field.set(
          instance,
          raw instanceof Number
              ? ((Number) raw).floatValue()
              : Float.parseFloat(String.valueOf(raw)));
    } else if (type == double.class || type == Double.class) {
      field.set(
          instance,
          raw instanceof Number
              ? ((Number) raw).doubleValue()
              : Double.parseDouble(String.valueOf(raw)));
    } else if (type == String.class) {
      field.set(instance, String.valueOf(raw));
    } else if (List.class.isAssignableFrom(type) && raw instanceof List<?>) {
      field.set(instance, new ArrayList<>((List<?>) raw));
    }
  }

  private static String serializeValue(Object value) {
    if (value == null) return "null";
    if (value instanceof String) return serializeString((String) value);
    if (value instanceof Boolean || value instanceof Number) return String.valueOf(value);
    if (value instanceof List<?>) {
      List<?> list = (List<?>) value;
      if (list.isEmpty()) return "[]";
      StringBuilder sb = new StringBuilder();
      for (Object item : list) {
        sb.append("\n  - ").append(item instanceof String ? serializeString((String) item) : item);
      }
      return sb.toString();
    }
    return String.valueOf(value);
  }

  private static String serializeString(String s) {
    if (s.isEmpty()) return "''";
    boolean needsQuotes =
        s.contains(":")
            || s.contains("#")
            || s.contains("'")
            || s.startsWith(" ")
            || s.endsWith(" ")
            || s.equals("true")
            || s.equals("false")
            || s.equals("null")
            || s.equals("yes")
            || s.equals("no")
            || s.matches("-?\\d+(\\.\\d+)?([eE][+-]?\\d+)?");
    if (!needsQuotes) return s;
    return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
  }

  private static List<Field> declaredConfigFields(Class<?> clazz) {
    List<Field> fields = new ArrayList<>();
    for (Field f : clazz.getDeclaredFields()) {
      if (f.isSynthetic() || Modifier.isStatic(f.getModifiers())) continue;
      f.setAccessible(true);
      fields.add(f);
    }
    return fields;
  }

  private static Config requireAnnotation(Class<?> clazz) {
    Config ann = clazz.getAnnotation(Config.class);
    if (ann == null)
      throw new IllegalArgumentException(clazz.getName() + " must be annotated with @Config");
    return ann;
  }

  @SuppressWarnings("unchecked")
  private static <T> T newInstance(Class<T> clazz) throws IOException {
    try {
      return clazz.getDeclaredConstructor().newInstance();
    } catch (Exception e) {
      throw new IOException(
          "Cannot instantiate config class "
              + clazz.getName()
              + " — ensure it has a public no-arg constructor",
          e);
    }
  }

  private static File getConfigFile(Path configDir, Config annotation) throws IOException {
    File dir = configDir.toFile();
    if (!dir.exists() && !dir.mkdirs()) {
      throw new IOException("Failed to create config directory: " + configDir);
    }
    return new File(dir, annotation.name() + "." + annotation.format().extension());
  }
}
