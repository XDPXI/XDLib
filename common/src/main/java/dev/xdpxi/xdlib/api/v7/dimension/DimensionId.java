package dev.xdpxi.xdlib.api.v7.dimension;

import java.util.regex.Pattern;

/**
 * A validated {@code namespace:path} identifier. Follows Minecraft's resource location rules:
 * namespace {@code [a-z0-9_.-]}, path {@code [a-z0-9_.-/]}.
 */
public final class DimensionId implements Comparable<DimensionId> {
  private static final Pattern NAMESPACE = Pattern.compile("[a-z0-9_.-]+");
  private static final Pattern PATH = Pattern.compile("[a-z0-9_./-]+");

  private final String namespace;
  private final String path;

  private DimensionId(String namespace, String path) {
    this.namespace = namespace;
    this.path = path;
  }

  /** Parses {@code ns:path}. A string without a colon uses the {@code minecraft} namespace. */
  public static DimensionId of(String id) {
    if (id == null) throw new DimensionException("Dimension id is null");
    int i = id.indexOf(':');
    String ns = i < 0 ? "minecraft" : id.substring(0, i);
    String p = i < 0 ? id : id.substring(i + 1);
    return of(ns, p);
  }

  public static DimensionId of(String namespace, String path) {
    if (namespace == null || !NAMESPACE.matcher(namespace).matches())
      throw new DimensionException(
          "Invalid namespace '" + namespace + "'. Allowed characters: a-z 0-9 _ . -");
    if (path == null || !PATH.matcher(path).matches() || path.startsWith("/") || path.endsWith("/"))
      throw new DimensionException(
          "Invalid path '" + path + "'. Allowed characters: a-z 0-9 _ . - /");
    return new DimensionId(namespace, path);
  }

  /** True when {@code id} is a valid {@code ns:path} (colon optional). */
  public static boolean isValid(String id) {
    try {
      of(id);
      return true;
    } catch (DimensionException e) {
      return false;
    }
  }

  public String namespace() {
    return namespace;
  }

  public String path() {
    return path;
  }

  /**
   * Path with slashes replaced, safe as a single file or folder name, e.g. {@code mymod_crystal}.
   */
  public String fileSafe() {
    return namespace + "_" + path.replace('/', '_');
  }

  @Override
  public boolean equals(Object o) {
    return o instanceof DimensionId
        && namespace.equals(((DimensionId) o).namespace)
        && path.equals(((DimensionId) o).path);
  }

  @Override
  public int hashCode() {
    return 31 * namespace.hashCode() + path.hashCode();
  }

  @Override
  public int compareTo(DimensionId o) {
    return toString().compareTo(o.toString());
  }

  @Override
  public String toString() {
    return namespace + ":" + path;
  }
}
