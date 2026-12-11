package dev.xdpxi.xdlib.api.v7.util;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Small TOML reader covering what mods.toml / neoforge.mods.toml use: comments, tables, arrays of
 * tables (including dotted names), basic/literal/multi-line strings, booleans, integers and arrays.
 * Values map to String, Boolean, Long, List, Map. Unsupported syntax throws, it is never skipped
 * silently.
 */
public final class Toml {
  private final String[] lines;
  private int ln;

  private Toml(String text) {
    this.lines = text.replace("\r\n", "\n").replace('\r', '\n').split("\n", -1);
  }

  public static Map<String, Object> parse(String text) {
    return new Toml(text).run();
  }

  @SuppressWarnings("unchecked")
  private Map<String, Object> run() {
    Map<String, Object> root = new LinkedHashMap<>();
    Map<String, Object> current = root;
    for (ln = 0; ln < lines.length; ln++) {
      String line = stripComment(lines[ln]).trim();
      if (line.isEmpty()) continue;
      if (line.startsWith("[[")) {
        if (!line.endsWith("]]")) throw err("Malformed array table header");
        String[] path = splitKey(line.substring(2, line.length() - 2));
        Map<String, Object> parent = root;
        for (int i = 0; i < path.length - 1; i++) parent = descend(parent, path[i]);
        Object existing = parent.get(path[path.length - 1]);
        List<Object> list;
        if (existing == null) {
          list = new ArrayList<>();
          parent.put(path[path.length - 1], list);
        } else if (existing instanceof List) {
          list = (List<Object>) existing;
        } else {
          throw err("Key '" + path[path.length - 1] + "' is not an array of tables");
        }
        Map<String, Object> t = new LinkedHashMap<>();
        list.add(t);
        current = t;
      } else if (line.startsWith("[")) {
        if (!line.endsWith("]")) throw err("Malformed table header");
        String[] path = splitKey(line.substring(1, line.length() - 1));
        Map<String, Object> t = root;
        for (String p : path) t = descend(t, p);
        current = t;
      } else {
        int eq = indexOfUnquoted(line, '=');
        if (eq < 0) throw err("Expected key = value");
        String[] key = splitKey(line.substring(0, eq));
        String rest = line.substring(eq + 1).trim();
        Map<String, Object> target = current;
        for (int i = 0; i < key.length - 1; i++) target = descend(target, key[i]);
        target.put(key[key.length - 1], value(rest));
      }
    }
    return root;
  }

  @SuppressWarnings("unchecked")
  private Map<String, Object> descend(Map<String, Object> m, String key) {
    Object o = m.get(key);
    if (o == null) {
      Map<String, Object> n = new LinkedHashMap<>();
      m.put(key, n);
      return n;
    }
    if (o instanceof Map) return (Map<String, Object>) o;
    if (o instanceof List) {
      List<Object> l = (List<Object>) o;
      if (!l.isEmpty() && l.get(l.size() - 1) instanceof Map)
        return (Map<String, Object>) l.get(l.size() - 1);
    }
    throw err("Key '" + key + "' is not a table");
  }

  private IllegalArgumentException err(String m) {
    return new IllegalArgumentException("Invalid TOML at line " + (ln + 1) + ": " + m);
  }

  private String[] splitKey(String k) {
    List<String> parts = new ArrayList<>();
    StringBuilder sb = new StringBuilder();
    char q = 0;
    for (int i = 0; i < k.length(); i++) {
      char c = k.charAt(i);
      if (q != 0) {
        if (c == q) q = 0;
        else sb.append(c);
      } else if (c == '"' || c == '\'') {
        q = c;
      } else if (c == '.') {
        parts.add(sb.toString().trim());
        sb.setLength(0);
      } else {
        sb.append(c);
      }
    }
    parts.add(sb.toString().trim());
    for (String p : parts) if (p.isEmpty()) throw err("Empty key segment");
    return parts.toArray(new String[0]);
  }

  private static int indexOfUnquoted(String s, char target) {
    char q = 0;
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if (q != 0) {
        if (c == '\\' && q == '"') i++;
        else if (c == q) q = 0;
      } else if (c == '"' || c == '\'') q = c;
      else if (c == target) return i;
    }
    return -1;
  }

  private static String stripComment(String s) {
    char q = 0;
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if (q != 0) {
        if (c == '\\' && q == '"') i++;
        else if (c == q) q = 0;
      } else if (c == '"' || c == '\'') q = c;
      else if (c == '#') return s.substring(0, i);
    }
    return s;
  }

  private Object value(String v) {
    if (v.startsWith("\"\"\"") || v.startsWith("'''")) return multiline(v);
    if (v.startsWith("\"")) return basicString(v);
    if (v.startsWith("'")) {
      int end = v.indexOf('\'', 1);
      if (end < 0) throw err("Unterminated literal string");
      return v.substring(1, end);
    }
    if (v.startsWith("[")) return array(v);
    if (v.equals("true")) return Boolean.TRUE;
    if (v.equals("false")) return Boolean.FALSE;
    try {
      return Long.parseLong(v.replace("_", ""));
    } catch (NumberFormatException e) {
      throw err("Unsupported value '" + v + "'");
    }
  }

  private String basicString(String v) {
    StringBuilder sb = new StringBuilder();
    int i = 1;
    while (i < v.length()) {
      char c = v.charAt(i++);
      if (c == '"') return sb.toString();
      if (c == '\\') {
        if (i >= v.length()) throw err("Bad escape");
        char e = v.charAt(i++);
        switch (e) {
          case 'n':
            sb.append('\n');
            break;
          case 't':
            sb.append('\t');
            break;
          case 'r':
            sb.append('\r');
            break;
          case '"':
            sb.append('"');
            break;
          case '\\':
            sb.append('\\');
            break;
          case 'u':
            sb.append((char) Integer.parseInt(v.substring(i, i + 4), 16));
            i += 4;
            break;
          default:
            throw err("Unsupported escape \\" + e);
        }
      } else sb.append(c);
    }
    throw err("Unterminated string");
  }

  private String multiline(String first) {
    String delim = first.substring(0, 3);
    boolean basic = delim.equals("\"\"\"");
    StringBuilder sb = new StringBuilder();
    String rest = first.substring(3);
    // Comments are not stripped inside multi-line strings, so re-read the raw line.
    rest = lines[ln].substring(lines[ln].indexOf(delim) + 3);
    boolean firstLine = true;
    while (true) {
      int end = rest.indexOf(delim);
      if (end >= 0) {
        sb.append(rest, 0, end);
        break;
      }
      if (!(firstLine && rest.isEmpty())) {
        sb.append(rest).append('\n');
      }
      firstLine = false;
      ln++;
      if (ln >= lines.length) throw err("Unterminated multi-line string");
      rest = lines[ln];
    }
    String out = sb.toString();
    if (basic) out = out.replace("\\n", "\n").replace("\\\"", "\"").replace("\\\\", "\\");
    return out;
  }

  private List<Object> array(String v) {
    // Gather lines until brackets balance (arrays may span lines).
    StringBuilder sb = new StringBuilder(v);
    while (depth(sb.toString()) > 0) {
      ln++;
      if (ln >= lines.length) throw err("Unterminated array");
      sb.append(' ').append(stripComment(lines[ln]).trim());
    }
    String body = sb.toString().trim();
    body = body.substring(1, body.lastIndexOf(']')).trim();
    List<Object> out = new ArrayList<>();
    int i = 0;
    while (i < body.length()) {
      while (i < body.length() && (body.charAt(i) == ',' || Character.isWhitespace(body.charAt(i))))
        i++;
      if (i >= body.length()) break;
      int j = i;
      char q = 0;
      int d = 0;
      while (j < body.length()) {
        char c = body.charAt(j);
        if (q != 0) {
          if (c == '\\' && q == '"') j++;
          else if (c == q) q = 0;
        } else if (c == '"' || c == '\'') q = c;
        else if (c == '[') d++;
        else if (c == ']') d--;
        else if (c == ',' && d == 0) break;
        j++;
      }
      out.add(value(body.substring(i, j).trim()));
      i = j;
    }
    return out;
  }

  private static int depth(String s) {
    int d = 0;
    char q = 0;
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if (q != 0) {
        if (c == '\\' && q == '"') i++;
        else if (c == q) q = 0;
      } else if (c == '"' || c == '\'') q = c;
      else if (c == '[') d++;
      else if (c == ']') d--;
    }
    return d;
  }
}
