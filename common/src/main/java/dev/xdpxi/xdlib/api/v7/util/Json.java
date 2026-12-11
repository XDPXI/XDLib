package dev.xdpxi.xdlib.api.v7.util;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Minimal strict JSON reader/writer. Dependency free, so it works in standalone tools without Gson.
 * Objects become {@code LinkedHashMap<String,Object>}, arrays {@code ArrayList<Object>}, numbers
 * {@code Double} (or {@code Long} when integral), plus String/Boolean/null.
 */
public final class Json {
  private final String s;
  private int p;

  private Json(String s) {
    this.s = s;
  }

  public static Object parse(String text) {
    Json j = new Json(text);
    j.ws();
    Object v = j.value();
    j.ws();
    if (j.p != j.s.length()) throw j.error("Trailing content");
    return v;
  }

  @SuppressWarnings("unchecked")
  public static Map<String, Object> parseObject(String text) {
    Object v = parse(text);
    if (!(v instanceof Map)) throw new IllegalArgumentException("JSON root is not an object");
    return (Map<String, Object>) v;
  }

  private IllegalArgumentException error(String msg) {
    int line = 1, col = 1;
    for (int i = 0; i < Math.min(p, s.length()); i++) {
      if (s.charAt(i) == '\n') {
        line++;
        col = 1;
      } else col++;
    }
    return new IllegalArgumentException(
        "Invalid JSON at line " + line + ", column " + col + ": " + msg);
  }

  private void ws() {
    while (p < s.length()) {
      char c = s.charAt(p);
      if (c == ' ' || c == '\t' || c == '\n' || c == '\r' || c == '\uFEFF') p++;
      else break;
    }
  }

  private Object value() {
    if (p >= s.length()) throw error("Unexpected end of input");
    char c = s.charAt(p);
    switch (c) {
      case '{':
        return object();
      case '[':
        return array();
      case '"':
        return string();
      case 't':
        return literal("true", Boolean.TRUE);
      case 'f':
        return literal("false", Boolean.FALSE);
      case 'n':
        return literal("null", null);
      default:
        if (c == '-' || (c >= '0' && c <= '9')) return number();
        throw error("Unexpected character '" + c + "'");
    }
  }

  private Object literal(String word, Object v) {
    if (!s.startsWith(word, p)) throw error("Expected " + word);
    p += word.length();
    return v;
  }

  private Map<String, Object> object() {
    Map<String, Object> m = new LinkedHashMap<>();
    p++;
    ws();
    if (p < s.length() && s.charAt(p) == '}') {
      p++;
      return m;
    }
    while (true) {
      ws();
      if (p >= s.length() || s.charAt(p) != '"') throw error("Expected string key");
      String k = string();
      ws();
      if (p >= s.length() || s.charAt(p) != ':') throw error("Expected ':'");
      p++;
      ws();
      m.put(k, value());
      ws();
      if (p >= s.length()) throw error("Unterminated object");
      char c = s.charAt(p++);
      if (c == '}') return m;
      if (c != ',') throw error("Expected ',' or '}'");
    }
  }

  private List<Object> array() {
    List<Object> l = new ArrayList<>();
    p++;
    ws();
    if (p < s.length() && s.charAt(p) == ']') {
      p++;
      return l;
    }
    while (true) {
      ws();
      l.add(value());
      ws();
      if (p >= s.length()) throw error("Unterminated array");
      char c = s.charAt(p++);
      if (c == ']') return l;
      if (c != ',') throw error("Expected ',' or ']'");
    }
  }

  private String string() {
    StringBuilder sb = new StringBuilder();
    p++;
    while (true) {
      if (p >= s.length()) throw error("Unterminated string");
      char c = s.charAt(p++);
      if (c == '"') return sb.toString();
      if (c == '\\') {
        if (p >= s.length()) throw error("Bad escape");
        char e = s.charAt(p++);
        switch (e) {
          case '"':
            sb.append('"');
            break;
          case '\\':
            sb.append('\\');
            break;
          case '/':
            sb.append('/');
            break;
          case 'b':
            sb.append('\b');
            break;
          case 'f':
            sb.append('\f');
            break;
          case 'n':
            sb.append('\n');
            break;
          case 'r':
            sb.append('\r');
            break;
          case 't':
            sb.append('\t');
            break;
          case 'u':
            if (p + 4 > s.length()) throw error("Bad unicode escape");
            try {
              sb.append((char) Integer.parseInt(s.substring(p, p + 4), 16));
            } catch (NumberFormatException ex) {
              throw error("Bad unicode escape");
            }
            p += 4;
            break;
          default:
            throw error("Bad escape \\" + e);
        }
      } else {
        sb.append(c);
      }
    }
  }

  private Object number() {
    int st = p;
    if (s.charAt(p) == '-') p++;
    while (p < s.length() && "0123456789.eE+-".indexOf(s.charAt(p)) >= 0) p++;
    String t = s.substring(st, p);
    try {
      if (t.indexOf('.') < 0 && t.indexOf('e') < 0 && t.indexOf('E') < 0) return Long.parseLong(t);
      return Double.parseDouble(t);
    } catch (NumberFormatException e) {
      throw error("Bad number '" + t + "'");
    }
  }

  // ---- writer ----

  public static String write(Object v) {
    StringBuilder sb = new StringBuilder();
    write(sb, v, 0);
    return sb.toString();
  }

  @SuppressWarnings("unchecked")
  private static void write(StringBuilder sb, Object v, int depth) {
    if (v == null) {
      sb.append("null");
    } else if (v instanceof String) {
      quote(sb, (String) v);
    } else if (v instanceof Boolean || v instanceof Integer || v instanceof Long) {
      sb.append(v);
    } else if (v instanceof Number) {
      double d = ((Number) v).doubleValue();
      if (d == Math.rint(d) && !Double.isInfinite(d)) sb.append((long) d);
      else sb.append(d);
    } else if (v instanceof Map) {
      Map<String, Object> m = (Map<String, Object>) v;
      if (m.isEmpty()) {
        sb.append("{}");
        return;
      }
      sb.append("{\n");
      int i = 0;
      for (Map.Entry<String, Object> e : m.entrySet()) {
        indent(sb, depth + 1);
        quote(sb, e.getKey());
        sb.append(": ");
        write(sb, e.getValue(), depth + 1);
        if (++i < m.size()) sb.append(',');
        sb.append('\n');
      }
      indent(sb, depth);
      sb.append('}');
    } else if (v instanceof Iterable) {
      List<Object> l = new ArrayList<>();
      for (Object o : (Iterable<Object>) v) l.add(o);
      if (l.isEmpty()) {
        sb.append("[]");
        return;
      }
      sb.append("[\n");
      for (int i = 0; i < l.size(); i++) {
        indent(sb, depth + 1);
        write(sb, l.get(i), depth + 1);
        if (i + 1 < l.size()) sb.append(',');
        sb.append('\n');
      }
      indent(sb, depth);
      sb.append(']');
    } else {
      throw new IllegalArgumentException("Cannot serialise " + v.getClass().getName());
    }
  }

  private static void indent(StringBuilder sb, int d) {
    for (int i = 0; i < d; i++) sb.append("  ");
  }

  private static void quote(StringBuilder sb, String s) {
    sb.append('"');
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      switch (c) {
        case '"':
          sb.append("\\\"");
          break;
        case '\\':
          sb.append("\\\\");
          break;
        case '\n':
          sb.append("\\n");
          break;
        case '\r':
          sb.append("\\r");
          break;
        case '\t':
          sb.append("\\t");
          break;
        default:
          if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
          else sb.append(c);
      }
    }
    sb.append('"');
  }

  // ---- typed accessors ----

  @SuppressWarnings("unchecked")
  public static Map<String, Object> obj(Object o, String key) {
    if (o instanceof Map) {
      Object v = ((Map<String, Object>) o).get(key);
      if (v instanceof Map) return (Map<String, Object>) v;
    }
    return null;
  }

  @SuppressWarnings("unchecked")
  public static List<Object> arr(Object o, String key) {
    if (o instanceof Map) {
      Object v = ((Map<String, Object>) o).get(key);
      if (v instanceof List) return (List<Object>) v;
    }
    return null;
  }

  @SuppressWarnings("unchecked")
  public static String str(Object o, String key) {
    if (o instanceof Map) {
      Object v = ((Map<String, Object>) o).get(key);
      if (v instanceof String) return (String) v;
    }
    return null;
  }

  @SuppressWarnings("unchecked")
  public static boolean bool(Object o, String key, boolean def) {
    if (o instanceof Map) {
      Object v = ((Map<String, Object>) o).get(key);
      if (v instanceof Boolean) return (Boolean) v;
    }
    return def;
  }
}
