package dev.xdpxi.xdlib.api.v7.dimension;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Saves and loads dimension definitions as JSON files, one per dimension, in a folder. Writes are
 * atomic. A broken file never stops the others from loading.
 */
public final class DimensionStore {
  /** Result of {@link #loadAll()}. */
  public static final class LoadResult {
    public final List<Dimension> dimensions = new ArrayList<>();

    /** File name mapped to the reason the file was skipped. */
    public final Map<String, String> errors = new LinkedHashMap<>();

    public final List<String> warnings = new ArrayList<>();
  }

  private final Path dir;

  public DimensionStore(Path dir) {
    this.dir = dir;
  }

  public Path directory() {
    return dir;
  }

  public Path fileFor(DimensionId id) {
    return dir.resolve(id.fileSafe() + ".json");
  }

  /** Writes the dimension, replacing any earlier file for the same id. */
  public void save(Dimension d) throws IOException {
    Files.createDirectories(dir);
    Path target = fileFor(d.id());
    Path tmp = target.resolveSibling(target.getFileName() + ".tmp");
    Files.write(tmp, d.toJson().getBytes(StandardCharsets.UTF_8));
    try {
      Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    } catch (java.nio.file.AtomicMoveNotSupportedException e) {
      Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
    }
  }

  /** Reads one dimension. Returns null when no file exists. Throws for an invalid file. */
  public Dimension load(DimensionId id) throws IOException {
    Path f = fileFor(id);
    if (!Files.isRegularFile(f)) return null;
    return parse(f, null);
  }

  /** Reads every {@code *.json} file. Invalid files go to {@link LoadResult#errors}. */
  public LoadResult loadAll() {
    LoadResult r = new LoadResult();
    if (!Files.isDirectory(dir)) return r;
    List<Path> files = new ArrayList<>();
    try (DirectoryStream<Path> s = Files.newDirectoryStream(dir, "*.json")) {
      for (Path p : s) files.add(p);
    } catch (IOException e) {
      r.errors.put(dir.toString(), "cannot list folder: " + e.getMessage());
      return r;
    }
    java.util.Collections.sort(files);
    for (Path p : files) {
      try {
        r.dimensions.add(parse(p, r.warnings));
      } catch (DimensionException | IOException e) {
        r.errors.put(p.getFileName().toString(), e.getMessage());
      }
    }
    return r;
  }

  public boolean delete(DimensionId id) throws IOException {
    return Files.deleteIfExists(fileFor(id));
  }

  private Dimension parse(Path file, List<String> warningSink) throws IOException {
    String text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
    DimensionCodec.Warnings w = new DimensionCodec.Warnings();
    Dimension d = DimensionCodec.fromJson(Dimension.class, text, w);
    if (warningSink != null)
      for (String m : w.messages) warningSink.add(file.getFileName() + " " + m);
    Dimension.Report r = DimensionValidator.validate(d);
    if (!r.ok()) throw new DimensionException(String.join("; ", r.errors));
    if (warningSink != null)
      for (String m : r.warnings) warningSink.add(file.getFileName() + ": " + m);
    return DimensionValidator.normalize(d);
  }
}
