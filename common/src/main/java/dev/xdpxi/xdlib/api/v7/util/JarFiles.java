package dev.xdpxi.xdlib.api.v7.util;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.jar.Manifest;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/** Helpers for reading and writing JAR (ZIP) files. */
public final class JarFiles {
  private JarFiles() {}

  /** A consumer that may throw {@link IOException}. */
  @FunctionalInterface
  public interface ClassConsumer {
    /**
     * @param internalName the class name with slashes and without {@code .class}, for example
     *     {@code a/b/C}
     * @param bytes the class file bytes
     */
    void accept(String internalName, byte[] bytes) throws IOException;
  }

  /** Reads an entry fully. Returns empty when the entry does not exist. */
  public static Optional<byte[]> readBytes(ZipFile zip, String name) throws IOException {
    ZipEntry entry = zip.getEntry(name);
    if (entry == null) return Optional.empty();
    try (InputStream in = zip.getInputStream(entry)) {
      return Optional.of(readAll(in));
    }
  }

  /** Reads an entry as UTF-8 text. Returns empty when the entry does not exist. */
  public static Optional<String> readText(ZipFile zip, String name) throws IOException {
    return readBytes(zip, name).map(b -> new String(b, StandardCharsets.UTF_8));
  }

  /**
   * Returns a main attribute of {@code META-INF/MANIFEST.MF}, or empty when the manifest or the
   * attribute is missing or unreadable.
   */
  public static Optional<String> manifestAttribute(ZipFile zip, String attribute) {
    ZipEntry entry = zip.getEntry("META-INF/MANIFEST.MF");
    if (entry == null) return Optional.empty();
    try (InputStream in = zip.getInputStream(entry)) {
      return Optional.ofNullable(new Manifest(in).getMainAttributes().getValue(attribute));
    } catch (IOException e) {
      return Optional.empty();
    }
  }

  /**
   * Returns true when the entry is a jar signature file ({@code META-INF/*.SF, *.RSA, *.DSA,
   * *.EC}). Signed jars fail verification after their classes change.
   */
  public static boolean isSignatureFile(String entryName) {
    if (!entryName.startsWith("META-INF/") || entryName.indexOf('/', 9) >= 0) return false;
    String n = entryName.toUpperCase();
    return n.endsWith(".SF") || n.endsWith(".RSA") || n.endsWith(".DSA") || n.endsWith(".EC");
  }

  /**
   * Returns true when the entry is a normal class file. Excludes {@code META-INF/} (for example
   * multi-release copies) and {@code module-info.class}.
   */
  public static boolean isClassEntry(ZipEntry entry) {
    String n = entry.getName();
    return !entry.isDirectory()
        && n.endsWith(".class")
        && !n.startsWith("META-INF/")
        && !n.equals("module-info.class");
  }

  /** Calls {@code consumer} for every normal class in the jar (see {@link #isClassEntry}). */
  public static void forEachClass(ZipFile zip, ClassConsumer consumer) throws IOException {
    Enumeration<? extends ZipEntry> entries = zip.entries();
    while (entries.hasMoreElements()) {
      ZipEntry entry = entries.nextElement();
      if (!isClassEntry(entry)) continue;
      byte[] bytes;
      try (InputStream in = zip.getInputStream(entry)) {
        bytes = readAll(in);
      }
      String name = entry.getName();
      consumer.accept(name.substring(0, name.length() - ".class".length()), bytes);
    }
  }

  /**
   * Writes a jar with reproducible output: every entry gets timestamp 0, and a name that was
   * already written is skipped, so the first entry wins.
   */
  public static final class Writer implements AutoCloseable {
    private final ZipOutputStream zip;
    private final Set<String> written = new HashSet<>();

    public Writer(OutputStream out) {
      this.zip = new ZipOutputStream(out);
    }

    /** Adds a file entry. Returns false when the name was already written. */
    public boolean put(String name, byte[] data) throws IOException {
      if (!written.add(name)) return false;
      ZipEntry entry = new ZipEntry(name);
      entry.setTime(0);
      zip.putNextEntry(entry);
      zip.write(data);
      zip.closeEntry();
      return true;
    }

    /** Adds a directory entry. Returns false when the name was already written. */
    public boolean putDirectory(String name) throws IOException {
      String dir = name.endsWith("/") ? name : name + "/";
      if (!written.add(dir)) return false;
      ZipEntry entry = new ZipEntry(dir);
      entry.setTime(0);
      zip.putNextEntry(entry);
      zip.closeEntry();
      return true;
    }

    /** Returns true when an entry with this name was already written. */
    public boolean contains(String name) {
      return written.contains(name);
    }

    @Override
    public void close() throws IOException {
      zip.close();
    }
  }

  /** Reads a stream to its end. Java 8 has no {@code InputStream.readAllBytes}. */
  private static byte[] readAll(InputStream in) throws IOException {
    java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
    byte[] buffer = new byte[8192];
    int n;
    while ((n = in.read(buffer)) != -1) out.write(buffer, 0, n);
    return out.toByteArray();
  }
}
