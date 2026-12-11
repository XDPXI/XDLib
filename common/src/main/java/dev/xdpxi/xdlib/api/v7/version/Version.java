package dev.xdpxi.xdlib.api.v7.version;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Version with dotted numeric components and an optional pre-release qualifier. Ordering: numeric
 * components compared left to right (missing = 0); a version with a qualifier sorts before the same
 * numbers without one. Build metadata after '+' is ignored.
 */
public final class Version implements Comparable<Version> {
  private final String raw;
  private final List<BigInteger> numbers = new ArrayList<>();
  private final String qualifier;

  private Version(String raw, List<BigInteger> numbers, String qualifier) {
    this.raw = raw;
    this.numbers.addAll(numbers);
    this.qualifier = qualifier;
  }

  public static Version parse(String text) {
    if (text == null) throw new IllegalArgumentException("Version is null");
    String t = text.trim();
    if (t.isEmpty()) throw new IllegalArgumentException("Version is empty");
    int plus = t.indexOf('+');
    String core = plus >= 0 ? t.substring(0, plus) : t;
    String qual = "";
    // Minecraft snapshots such as 24w14a and pre-releases such as 1.21-pre2 are handled as
    // qualifiers.
    int dash = core.indexOf('-');
    if (dash >= 0) {
      qual = core.substring(dash + 1);
      core = core.substring(0, dash);
    }
    List<BigInteger> nums = new ArrayList<>();
    if (!core.isEmpty()) {
      for (String part : core.split("\\.")) {
        if (part.isEmpty()) throw new IllegalArgumentException("Malformed version '" + text + "'");
        if (!part.chars().allMatch(Character::isDigit)) {
          // Non numeric component (for example "x"): treat as qualifier text.
          qual = part + (qual.isEmpty() ? "" : "-" + qual);
          break;
        }
        nums.add(new BigInteger(part));
      }
    }
    if (nums.isEmpty() && qual.isEmpty())
      throw new IllegalArgumentException("Malformed version '" + text + "'");
    return new Version(t, nums, qual);
  }

  public static boolean isParseable(String text) {
    try {
      parse(text);
      return true;
    } catch (IllegalArgumentException e) {
      return false;
    }
  }

  public int component(int i) {
    return i < numbers.size() ? numbers.get(i).intValue() : 0;
  }

  public int componentCount() {
    return numbers.size();
  }

  public String qualifier() {
    return qualifier;
  }

  @Override
  public int compareTo(Version o) {
    int n = Math.max(numbers.size(), o.numbers.size());
    for (int i = 0; i < n; i++) {
      BigInteger a = i < numbers.size() ? numbers.get(i) : BigInteger.ZERO;
      BigInteger b = i < o.numbers.size() ? o.numbers.get(i) : BigInteger.ZERO;
      int c = a.compareTo(b);
      if (c != 0) return c;
    }
    if (qualifier.isEmpty() && o.qualifier.isEmpty()) return 0;
    if (qualifier.isEmpty()) return 1;
    if (o.qualifier.isEmpty()) return -1;
    return qualifier.compareToIgnoreCase(o.qualifier);
  }

  @Override
  public boolean equals(Object o) {
    return o instanceof Version && compareTo((Version) o) == 0;
  }

  @Override
  public int hashCode() {
    List<BigInteger> trimmed = new ArrayList<>(numbers);
    while (!trimmed.isEmpty() && trimmed.get(trimmed.size() - 1).signum() == 0)
      trimmed.remove(trimmed.size() - 1);
    return Objects.hash(trimmed, qualifier.toLowerCase());
  }

  @Override
  public String toString() {
    return raw;
  }
}
