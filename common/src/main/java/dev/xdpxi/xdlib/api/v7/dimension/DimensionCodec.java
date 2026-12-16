package dev.xdpxi.xdlib.api.v7.dimension;

import dev.xdpxi.xdlib.api.v7.util.Json;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reflection based JSON mapper for the dimension config classes. Config classes have public
 * non-final fields with defaults and a no-arg constructor. Fields missing from JSON keep their
 * defaults. Unknown keys are reported as warnings and ignored, so older and newer files still load.
 */
public final class DimensionCodec {
  private static final String PKG = "dev.xdpxi.xdlib.api.v7.dimension";

  private DimensionCodec() {}

  /** Collects non-fatal problems found while decoding. */
  public static final class Warnings {
    public final List<String> messages = new ArrayList<>();

    void add(String path, String message) {
      messages.add(path + ": " + message);
    }
  }

  // ---- encode ----

  /** Converts a config object to a JSON friendly map tree. */
  public static Object encode(Object o) {
    if (o == null) return null;
    Class<?> c = o.getClass();
    if (o instanceof String || o instanceof Boolean) return o;
    if (o instanceof Number) return o;
    if (o instanceof Enum) return ((Enum<?>) o).name().toLowerCase(java.util.Locale.ROOT);
    if (o instanceof Map) {
      Map<String, Object> out = new LinkedHashMap<>();
      for (Map.Entry<?, ?> e : ((Map<?, ?>) o).entrySet())
        out.put(String.valueOf(e.getKey()), encode(e.getValue()));
      return out;
    }
    if (o instanceof Iterable) {
      List<Object> out = new ArrayList<>();
      for (Object x : (Iterable<?>) o) out.add(encode(x));
      return out;
    }
    if (!c.getName().startsWith(PKG)) throw new DimensionException("Cannot encode " + c.getName());
    Map<String, Object> out = new LinkedHashMap<>();
    for (Field f : fields(c)) {
      try {
        Object v = f.get(o);
        if (v != null) out.put(f.getName(), encode(v));
      } catch (IllegalAccessException e) {
        throw new DimensionException("Cannot read " + f, e);
      }
    }
    return out;
  }

  public static String toJson(Object o) {
    return Json.write(encode(o));
  }

  // ---- decode ----

  public static <T> T fromJson(Class<T> type, String json, Warnings warnings) {
    Map<String, Object> m;
    try {
      m = Json.parseObject(json);
    } catch (IllegalArgumentException e) {
      throw new DimensionException(e.getMessage(), e);
    }
    return decode(type, m, warnings);
  }

  public static <T> T decode(Class<T> type, Object tree, Warnings warnings) {
    return type.cast(decode(type, type, tree, "$", warnings));
  }

  /** Deep copy through the codec. */
  public static <T> T copy(T o, Class<T> type) {
    return decode(type, encode(o), new Warnings());
  }

  @SuppressWarnings({"unchecked", "rawtypes"})
  private static Object decode(Class<?> raw, Type generic, Object v, String path, Warnings w) {
    if (v == null) return null;
    try {
      if (raw == String.class) return String.valueOf(v);
      if (raw == boolean.class || raw == Boolean.class) {
        if (v instanceof Boolean) return v;
        throw bad(path, "boolean", v);
      }
      if (Number.class.isAssignableFrom(raw) || raw.isPrimitive()) {
        if (!(v instanceof Number)) throw bad(path, "number", v);
        Number n = (Number) v;
        if (raw == int.class || raw == Integer.class) return n.intValue();
        if (raw == long.class || raw == Long.class) return n.longValue();
        if (raw == double.class || raw == Double.class) return n.doubleValue();
        if (raw == float.class || raw == Float.class) return n.floatValue();
        if (raw == short.class || raw == Short.class) return n.shortValue();
        if (raw == byte.class || raw == Byte.class) return n.byteValue();
        throw new DimensionException(path + ": unsupported number type " + raw);
      }
      if (raw.isEnum()) {
        String s = String.valueOf(v);
        for (Object c : raw.getEnumConstants())
          if (((Enum<?>) c).name().equalsIgnoreCase(s)) return c;
        throw new DimensionException(
            path + ": unknown value '" + s + "' for " + raw.getSimpleName());
      }
      if (raw == Object.class) return v;
      if (Map.class.isAssignableFrom(raw)) {
        if (!(v instanceof Map)) throw bad(path, "object", v);
        Type valueType = typeArg(generic, 1);
        Class<?> vc = rawOf(valueType);
        Map<String, Object> out = new LinkedHashMap<>();
        for (Map.Entry<String, Object> e : ((Map<String, Object>) v).entrySet())
          out.put(e.getKey(), decode(vc, valueType, e.getValue(), path + "." + e.getKey(), w));
        return out;
      }
      if (List.class.isAssignableFrom(raw)) {
        if (!(v instanceof List)) throw bad(path, "array", v);
        Type el = typeArg(generic, 0);
        Class<?> ec = rawOf(el);
        List<Object> out = new ArrayList<>();
        int i = 0;
        for (Object x : (List<Object>) v) out.add(decode(ec, el, x, path + "[" + (i++) + "]", w));
        return out;
      }
      if (raw.getName().startsWith(PKG)) {
        if (!(v instanceof Map)) throw bad(path, "object", v);
        Constructor<?> ctor = raw.getDeclaredConstructor();
        ctor.setAccessible(true);
        Object inst = ctor.newInstance();
        Map<String, Object> m = (Map<String, Object>) v;
        Map<String, Field> byName = new LinkedHashMap<>();
        for (Field f : fields(raw)) byName.put(f.getName(), f);
        for (Map.Entry<String, Object> e : m.entrySet()) {
          Field f = byName.get(e.getKey());
          if (f == null) {
            if (w != null) w.add(path, "unknown key '" + e.getKey() + "' ignored");
            continue;
          }
          f.set(
              inst,
              decode(f.getType(), f.getGenericType(), e.getValue(), path + "." + e.getKey(), w));
        }
        return inst;
      }
      throw new DimensionException(path + ": unsupported type " + raw.getName());
    } catch (ReflectiveOperationException e) {
      throw new DimensionException(path + ": " + e, e);
    }
  }

  private static DimensionException bad(String path, String expected, Object got) {
    return new DimensionException(
        path + ": expected " + expected + " but found " + got.getClass().getSimpleName());
  }

  private static Type typeArg(Type t, int i) {
    if (t instanceof ParameterizedType) {
      Type[] a = ((ParameterizedType) t).getActualTypeArguments();
      if (i < a.length) return a[i];
    }
    return Object.class;
  }

  private static Class<?> rawOf(Type t) {
    if (t instanceof Class) return (Class<?>) t;
    if (t instanceof ParameterizedType) return (Class<?>) ((ParameterizedType) t).getRawType();
    return Object.class;
  }

  private static List<Field> fields(Class<?> c) {
    List<Field> out = new ArrayList<>();
    for (Field f : c.getFields()) {
      int m = f.getModifiers();
      if (Modifier.isStatic(m) || Modifier.isTransient(m) || f.isSynthetic()) continue;
      if (Modifier.isFinal(m)) continue;
      out.add(f);
    }
    return out;
  }
}
