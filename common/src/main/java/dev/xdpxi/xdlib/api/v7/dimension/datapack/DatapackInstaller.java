package dev.xdpxi.xdlib.api.v7.dimension.datapack;

import dev.xdpxi.xdlib.api.v7.dimension.DimensionException;
import dev.xdpxi.xdlib.api.v7.util.Json;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/**
 * Writes a {@link Pack} to a folder. The installer only ever touches a folder that it created
 * itself, found by the manifest file inside. It never overwrites a foreign folder and never writes
 * outside the target folder.
 */
public final class DatapackInstaller {
  /** Folder name used inside {@code <world>/datapacks}. */
  public static final String PACK_NAME = "xdlib_dimensions";

  /** Marker file listing the files the installer wrote. */
  public static final String MANIFEST = "xdlib_manifest.json";

  /** Result of one install. */
  public static final class Result {
    public int written;
    public int unchanged;
    public int removed;

    public boolean changed() {
      return written > 0 || removed > 0;
    }
  }

  private DatapackInstaller() {}

  /**
   * Installs {@code pack} into {@code dir}. Creates the folder when missing. Removes files that an
   * earlier install wrote and the new pack no longer has.
   *
   * @throws DimensionException when the folder exists but was not made by this installer
   */
  public static Result install(Path dir, Pack pack) throws IOException {
    Path root = dir.toAbsolutePath().normalize();
    List<String> previous = readManifest(root);
    if (Files.exists(root) && previous == null && !isEmpty(root)) {
      throw new DimensionException(
          "Refusing to write into " + root + ": the folder exists and was not created by XDLib.");
    }
    Files.createDirectories(root);
    Result result = new Result();
    TreeSet<String> now = new TreeSet<>();
    for (Map.Entry<String, byte[]> e : pack.files.entrySet()) {
      String rel = e.getKey();
      Path target = resolveInside(root, rel);
      now.add(rel);
      if (Files.isRegularFile(target) && Arrays.equals(Files.readAllBytes(target), e.getValue())) {
        result.unchanged++;
        continue;
      }
      writeAtomic(target, e.getValue());
      result.written++;
    }
    if (previous != null) {
      for (String rel : previous) {
        if (now.contains(rel)) continue;
        Path target = resolveInside(root, rel);
        if (Files.deleteIfExists(target)) result.removed++;
        pruneEmptyParents(root, target.getParent());
      }
    }
    Map<String, Object> man = new LinkedHashMap<>();
    man.put("generator", "XDLib dimensions");
    man.put("files", new ArrayList<Object>(now));
    writeAtomic(root.resolve(MANIFEST), Json.write(man).getBytes(StandardCharsets.UTF_8));
    return result;
  }

  /** Removes a folder made by {@link #install}. Does nothing for a folder it did not make. */
  public static boolean uninstall(Path dir) throws IOException {
    Path root = dir.toAbsolutePath().normalize();
    List<String> files = readManifest(root);
    if (files == null) return false;
    for (String rel : files) {
      Path t = resolveInside(root, rel);
      Files.deleteIfExists(t);
      pruneEmptyParents(root, t.getParent());
    }
    Files.deleteIfExists(root.resolve(MANIFEST));
    pruneEmptyParents(root, root);
    return true;
  }

  /** True when {@code dir} holds a folder made by this installer. */
  public static boolean isOurs(Path dir) {
    try {
      return readManifest(dir.toAbsolutePath().normalize()) != null;
    } catch (IOException e) {
      return false;
    }
  }

  private static boolean isEmpty(Path dir) throws IOException {
    if (!Files.isDirectory(dir)) return false;
    try (DirectoryStream<Path> s = Files.newDirectoryStream(dir)) {
      return !s.iterator().hasNext();
    }
  }

  private static Path resolveInside(Path root, String rel) {
    if (rel.isEmpty()
        || rel.contains("..")
        || rel.startsWith("/")
        || rel.contains("\\")
        || rel.contains(":")) throw new DimensionException("Unsafe path in datapack: " + rel);
    Path p = root.resolve(rel).normalize();
    if (!p.startsWith(root)) throw new DimensionException("Unsafe path in datapack: " + rel);
    // The check above is lexical. A link inside the pack folder could still point out of it, so
    // refuse any link on the way from the root to the target.
    if (isLink(root))
      throw new DimensionException("Refusing to use a link as pack folder: " + root);
    Path cur = root;
    for (Path part : root.relativize(p)) {
      cur = cur.resolve(part);
      if (isLink(cur))
        throw new DimensionException("Refusing to follow a link in the pack: " + cur);
    }
    return p;
  }

  /** True for a symbolic link, and for other reparse points such as Windows junctions. */
  private static boolean isLink(Path p) {
    try {
      BasicFileAttributes a =
          Files.readAttributes(p, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
      return a.isSymbolicLink() || a.isOther();
    } catch (IOException e) {
      return false; // Missing path: nothing to follow.
    }
  }

  private static void writeAtomic(Path target, byte[] bytes) throws IOException {
    Files.createDirectories(target.getParent());
    Path tmp = target.resolveSibling(target.getFileName() + ".tmp");
    Files.write(tmp, bytes);
    try {
      Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    } catch (java.nio.file.AtomicMoveNotSupportedException e) {
      Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
    }
  }

  private static void pruneEmptyParents(Path root, Path from) throws IOException {
    Path p = from;
    while (p != null && p.startsWith(root) && !p.equals(root.getParent())) {
      if (p.equals(root) && Files.exists(p.resolve(MANIFEST))) return;
      if (!Files.isDirectory(p) || !isEmpty(p)) return;
      Files.delete(p);
      p = p.getParent();
    }
  }

  private static List<String> readManifest(Path root) throws IOException {
    Path m = root.resolve(MANIFEST);
    if (!Files.isRegularFile(m)) return null;
    try {
      Map<String, Object> o =
          Json.parseObject(new String(Files.readAllBytes(m), StandardCharsets.UTF_8));
      List<Object> files = Json.arr(o, "files");
      if (files == null) return null;
      List<String> out = new ArrayList<>();
      for (Object f : files) out.add(String.valueOf(f));
      return out;
    } catch (IllegalArgumentException e) {
      return null;
    }
  }
}
