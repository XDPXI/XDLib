package dev.xdpxi.xdlib.api.v7.dimension.datapack;

import dev.xdpxi.xdlib.api.v7.dimension.DimensionException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A Minecraft release version such as {@code 1.21.4} or {@code 26.1}. Snapshots are not supported.
 */
public final class McVersion implements Comparable<McVersion> {
  private static final Pattern P = Pattern.compile("^(\\d+)\\.(\\d+)(?:\\.(\\d+))?(?:[-+].*)?$");

  public final int major;
  public final int minor;
  public final int patch;

  public McVersion(int major, int minor, int patch) {
    this.major = major;
    this.minor = minor;
    this.patch = patch;
  }

  public static McVersion parse(String text) {
    Matcher m = P.matcher(text == null ? "" : text.trim());
    if (!m.matches()) throw new DimensionException("Unrecognised Minecraft version '" + text + "'");
    return new McVersion(
        Integer.parseInt(m.group(1)),
        Integer.parseInt(m.group(2)),
        m.group(3) == null ? 0 : Integer.parseInt(m.group(3)));
  }

  public boolean atLeast(int major, int minor, int patch) {
    return compareTo(new McVersion(major, minor, patch)) >= 0;
  }

  @Override
  public int compareTo(McVersion o) {
    if (major != o.major) return Integer.compare(major, o.major);
    if (minor != o.minor) return Integer.compare(minor, o.minor);
    return Integer.compare(patch, o.patch);
  }

  @Override
  public boolean equals(Object o) {
    return o instanceof McVersion && compareTo((McVersion) o) == 0;
  }

  @Override
  public int hashCode() {
    return major * 10000 + minor * 100 + patch;
  }

  @Override
  public String toString() {
    return major + "." + minor + (patch > 0 ? "." + patch : "");
  }
}
