package dev.xdpxi.xdlib.api.v7.version;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A set of acceptable versions, expressed as alternatives (OR) of comparator lists (AND). Supports
 * Maven/Forge intervals ({@code [1.21,1.22)}) and Fabric/Quilt predicates ({@code >=1.21 <1.22},
 * {@code ~1.21}, {@code ^1.21}, {@code 1.21.x}, {@code a || b}, {@code *}).
 */
public final class VersionRange {
  private enum Op {
    GE,
    GT,
    LE,
    LT,
    EQ
  }

  private static final class Cond {
    final Op op;
    final Version v;

    Cond(Op op, Version v) {
      this.op = op;
      this.v = v;
    }

    boolean test(Version x) {
      int c = x.compareTo(v);
      switch (op) {
        case GE:
          return c >= 0;
        case GT:
          return c > 0;
        case LE:
          return c <= 0;
        case LT:
          return c < 0;
        default:
          return c == 0;
      }
    }

    @Override
    public String toString() {
      String o;
      switch (op) {
        case GE:
          o = ">=";
          break;
        case GT:
          o = ">";
          break;
        case LE:
          o = "<=";
          break;
        case LT:
          o = "<";
          break;
        default:
          o = "=";
          break;
      }
      return o + v;
    }
  }

  public static final VersionRange ANY =
      new VersionRange("*", Collections.<List<Cond>>emptyList(), true);

  private final String source;
  private final List<List<Cond>> alternatives;
  private final boolean any;

  private VersionRange(String source, List<List<Cond>> alts, boolean any) {
    this.source = source;
    this.alternatives = alts;
    this.any = any;
  }

  /** Parses either syntax; a string starting with '[' or '(' is Maven, anything else Fabric. */
  public static VersionRange parse(String text) {
    return parse(text, false);
  }

  /**
   * @param plainMeansMinimum when true a bare version ("1.21") means ">= 1.21" as in Forge/NeoForge
   *     metadata; when false it means exactly that version as in Fabric metadata.
   */
  public static VersionRange parse(String text, boolean plainMeansMinimum) {
    if (text == null) return ANY;
    String t = text.trim();
    if (t.isEmpty() || t.equals("*")) return ANY;
    List<List<Cond>> alts = new ArrayList<>();
    if (t.startsWith("[") || t.startsWith("(")) {
      parseMaven(t, alts);
    } else {
      for (String alt : t.split("\\|\\|")) {
        List<Cond> conds = new ArrayList<>();
        for (String tok : alt.trim().split("\\s+")) {
          if (tok.isEmpty()) continue;
          if (tok.equals("*")) continue;
          parseFabricToken(tok, plainMeansMinimum, conds);
        }
        alts.add(conds);
      }
    }
    boolean allEmpty = true;
    for (List<Cond> a : alts) if (!a.isEmpty()) allEmpty = false;
    if (allEmpty) return new VersionRange(t, Collections.<List<Cond>>emptyList(), true);
    return new VersionRange(t, alts, false);
  }

  private static void parseMaven(String t, List<List<Cond>> alts) {
    int i = 0;
    while (i < t.length()) {
      char open = t.charAt(i);
      if (open == ',' || open == ' ') {
        i++;
        continue;
      }
      if (open != '[' && open != '(')
        throw new IllegalArgumentException("Malformed version range '" + t + "'");
      int end = -1;
      for (int j = i + 1; j < t.length(); j++) {
        char c = t.charAt(j);
        if (c == ']' || c == ')') {
          end = j;
          break;
        }
      }
      if (end < 0) throw new IllegalArgumentException("Unterminated version range '" + t + "'");
      char close = t.charAt(end);
      String body = t.substring(i + 1, end);
      List<Cond> conds = new ArrayList<>();
      int comma = body.indexOf(',');
      if (comma < 0) {
        if (open != '[' || close != ']')
          throw new IllegalArgumentException("Malformed version range '" + t + "'");
        conds.add(new Cond(Op.EQ, Version.parse(body.trim())));
      } else {
        String lo = body.substring(0, comma).trim();
        String hi = body.substring(comma + 1).trim();
        if (!lo.isEmpty()) conds.add(new Cond(open == '[' ? Op.GE : Op.GT, Version.parse(lo)));
        if (!hi.isEmpty()) conds.add(new Cond(close == ']' ? Op.LE : Op.LT, Version.parse(hi)));
      }
      alts.add(conds);
      i = end + 1;
    }
  }

  private static void parseFabricToken(String tok, boolean plainMin, List<Cond> out) {
    Op op = Op.EQ;
    String v = tok;
    if (tok.startsWith(">=")) {
      op = Op.GE;
      v = tok.substring(2);
    } else if (tok.startsWith("<=")) {
      op = Op.LE;
      v = tok.substring(2);
    } else if (tok.startsWith(">")) {
      op = Op.GT;
      v = tok.substring(1);
    } else if (tok.startsWith("<")) {
      op = Op.LT;
      v = tok.substring(1);
    } else if (tok.startsWith("=")) {
      op = Op.EQ;
      v = tok.substring(1);
    } else if (tok.startsWith("~")) {
      Version base = Version.parse(stripWildcards(tok.substring(1)));
      out.add(new Cond(Op.GE, base));
      out.add(new Cond(Op.LT, bump(base, base.componentCount() >= 2 ? 1 : 0)));
      return;
    } else if (tok.startsWith("^")) {
      Version base = Version.parse(stripWildcards(tok.substring(1)));
      out.add(new Cond(Op.GE, base));
      out.add(new Cond(Op.LT, bump(base, 0)));
      return;
    }
    v = v.trim();
    if (v.endsWith(".x")
        || v.endsWith(".X")
        || v.endsWith(".*")
        || v.equals("x")
        || v.equals("*")) {
      if (v.equals("x") || v.equals("*")) return;
      Version base = Version.parse(stripWildcards(v));
      out.add(new Cond(Op.GE, base));
      out.add(new Cond(Op.LT, bump(base, base.componentCount() - 1)));
      return;
    }
    if (op == Op.EQ && plainMin && tok.equals(v)) op = Op.GE;
    out.add(new Cond(op, Version.parse(v)));
  }

  private static String stripWildcards(String v) {
    String r = v;
    while (r.endsWith(".x") || r.endsWith(".X") || r.endsWith(".*"))
      r = r.substring(0, r.length() - 2);
    return r;
  }

  /** Returns a version where component {@code idx} is incremented and later components dropped. */
  private static Version bump(Version v, int idx) {
    StringBuilder sb = new StringBuilder();
    for (int i = 0; i <= idx; i++) {
      if (i > 0) sb.append('.');
      sb.append(i == idx ? v.component(i) + 1 : v.component(i));
    }
    return Version.parse(sb.toString());
  }

  /**
   * Renders this range in Fabric/Quilt predicate syntax so Maven-style Forge ranges can be written
   * to fabric.mod.json.
   */
  public String toFabricString() {
    if (any) return "*";
    StringBuilder sb = new StringBuilder();
    for (List<Cond> alt : alternatives) {
      if (alt.isEmpty()) return "*";
      if (sb.length() > 0) sb.append(" || ");
      for (int i = 0; i < alt.size(); i++) {
        if (i > 0) sb.append(' ');
        sb.append(alt.get(i));
      }
    }
    return sb.toString();
  }

  public boolean isAny() {
    return any;
  }

  public boolean matches(Version v) {
    if (any) return true;
    for (List<Cond> alt : alternatives) {
      boolean ok = true;
      for (Cond c : alt) {
        if (!c.test(v)) {
          ok = false;
          break;
        }
      }
      if (ok) return true;
    }
    return false;
  }

  public boolean matches(String version) {
    return matches(Version.parse(version));
  }

  @Override
  public String toString() {
    return source;
  }
}
