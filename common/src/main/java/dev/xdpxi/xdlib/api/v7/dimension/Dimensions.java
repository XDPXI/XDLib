package dev.xdpxi.xdlib.api.v7.dimension;

import static dev.xdpxi.xdlib.Common.log;

import dev.xdpxi.xdlib.api.v7.dimension.datapack.DatapackInstaller;
import dev.xdpxi.xdlib.api.v7.dimension.datapack.DatapackWriter;
import dev.xdpxi.xdlib.api.v7.dimension.datapack.FormatProfile;
import dev.xdpxi.xdlib.api.v7.dimension.datapack.Pack;
import dev.xdpxi.xdlib.api.v7.dimension.platform.ApplyReport;
import dev.xdpxi.xdlib.api.v7.dimension.platform.Capabilities;
import dev.xdpxi.xdlib.api.v7.dimension.platform.DimensionBackend;
import dev.xdpxi.xdlib.api.v7.dimension.platform.DimensionState;
import dev.xdpxi.xdlib.api.v7.dimension.platform.PlatformDetector;
import dev.xdpxi.xdlib.api.v7.dimension.platform.UnsupportedBackend;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Entry point of the Dimensions API: create, register and manage custom dimensions on Fabric,
 * NeoForge, Forge and Bukkit with the same code.
 *
 * <pre>{@code
 * Dimension crystal = Dimensions.create("mymod:crystal_world")
 *     .displayName("Crystal World")
 *     .worldGen(WorldGen.preset(WorldGenPreset.OVERWORLD)
 *         .noise(n -> n.scale(1.5).amplitude(80))
 *         .surface(s -> s.topBlock(Blocks.AMETHYST_BLOCK).fillerBlock(Blocks.STONE).depth(5))
 *         .features(f -> f.addTrees().addOres())
 *         .structures(s -> s.addVanillaStructures()))
 *     .build();
 * Dimensions.register(crystal);
 * }</pre>
 *
 * <p>Register in your mod or plugin initializer. Registration validates the definition, saves a
 * JSON snapshot to {@code config/xdlib/dimensions}, and asks the platform backend to create the
 * dimension. See {@code docs/dimensions/README.md} for what each platform supports.
 */
public final class Dimensions {
  private static final Object LOCK = new Object();
  private static final Map<DimensionId, Dimension> REGISTRY = new LinkedHashMap<>();
  private static DimensionBackend backend;
  private static boolean frozen;
  private static boolean bootstrapped;

  private Dimensions() {}

  // ---- create ----

  /**
   * Starts a dimension. {@code id} is {@code namespace:path}, for example {@code
   * mymod:crystal_world}.
   */
  public static Dimension.Builder create(String id) {
    return new Dimension.Builder(id);
  }

  // ---- register ----

  /**
   * Registers a dimension. Returns the registered (normalized) copy.
   *
   * @throws DimensionException when the definition is invalid or the id is taken by a different
   *     definition
   * @throws IllegalStateException after {@link #freeze()}
   */
  public static Dimension register(Dimension dimension) {
    return register(dimension, false);
  }

  /**
   * Registers a dimension.
   *
   * <p>The first registration saves a JSON snapshot. On later starts the snapshot protects existing
   * world data: if {@code type.minY}, {@code type.height} or {@code worldGen.seed} differ from the
   * snapshot, the snapshot values win and an error is logged, because changing them corrupts chunks
   * that already exist. Pass {@code allowIncompatibleChange = true} to accept the change.
   */
  public static Dimension register(Dimension dimension, boolean allowIncompatibleChange) {
    return registerAll(allowIncompatibleChange, dimension).get(0);
  }

  /** Registers several dimensions and applies them to the platform once. */
  public static List<Dimension> registerAll(Dimension... dimensions) {
    return registerAll(false, dimensions);
  }

  private static List<Dimension> registerAll(boolean allowIncompatible, Dimension... dimensions) {
    List<Dimension> out = new ArrayList<>();
    synchronized (LOCK) {
      if (frozen)
        throw new IllegalStateException(
            "Dimension registration is closed. Register before Dimensions.freeze().");
      DimensionBackend b = backend();
      for (Dimension in : dimensions) {
        Dimension.Report r = DimensionValidator.validate(in);
        if (!r.ok())
          throw new DimensionException(
              "Invalid dimension '"
                  + (in == null ? null : in.id)
                  + "':\n  - "
                  + String.join("\n  - ", r.errors));
        Dimension d = DimensionValidator.normalize(in);
        DimensionId id = d.id();
        Dimension existing = REGISTRY.get(id);
        if (existing != null) {
          if (existing.toJson().equals(d.toJson())) {
            out.add(existing);
            continue;
          }
          throw new DimensionException(
              "Dimension '" + id + "' is already registered with a different definition.");
        }
        for (String w : r.warnings) log.warn("[Dimensions] {}: {}", id, w);
        d = reconcile(d, b, allowIncompatible);
        REGISTRY.put(id, d);
        out.add(d);
      }
      apply(b);
    }
    return out;
  }

  /** Compares with the saved snapshot, protects world data, and saves. */
  private static Dimension reconcile(Dimension d, DimensionBackend b, boolean allowIncompatible) {
    if (!persistEnabled() || b == null) return d;
    DimensionStore store = new DimensionStore(b.dimensionConfigDir());
    try {
      Dimension saved = null;
      try {
        saved = store.load(d.id());
      } catch (DimensionException e) {
        log.error(
            "[Dimensions] Saved file for {} is invalid and will be replaced: {}",
            d.id(),
            e.getMessage());
      }
      if (saved != null && !allowIncompatible) {
        boolean heightChanged =
            saved.type.minY != d.type.minY || saved.type.height != d.type.height;
        boolean seedChanged = !java.util.Objects.equals(saved.worldGen.seed, d.worldGen.seed);
        if (heightChanged || seedChanged) {
          log.error(
              "[Dimensions] {} changed type.minY, type.height or worldGen.seed since it was first saved."
                  + " That corrupts existing chunks. Keeping the saved values. Delete {} or pass"
                  + " allowIncompatibleChange=true to accept the change.",
              d.id(),
              store.fileFor(d.id()));
          d.type.minY = saved.type.minY;
          d.type.height = saved.type.height;
          d.type.logicalHeight = Math.min(d.type.logicalHeight, d.type.height);
          d.worldGen.seed = saved.worldGen.seed;
        }
      }
      if (saved == null || !saved.toJson().equals(d.toJson())) store.save(d);
    } catch (IOException | RuntimeException e) {
      log.warn("[Dimensions] Cannot save {}: {}", d.id(), e.toString());
    }
    return d;
  }

  private static boolean persistEnabled() {
    return !"false".equalsIgnoreCase(System.getProperty("xdlib.dimensions.persist"));
  }

  private static void apply(DimensionBackend b) {
    if (b == null) return;
    try {
      ApplyReport r = b.apply(new ArrayList<>(REGISTRY.values()));
      for (String m : r.messages) log.info("[Dimensions] {}", m);
      for (String w : r.warnings) log.warn("[Dimensions] {}", w);
      for (String e : r.errors) log.error("[Dimensions] {}", e);
      if (r.restartRequired)
        log.info(
            "[Dimensions] The dimension data changed. If the world is already open, reload or restart it.");
    } catch (RuntimeException e) {
      log.error("[Dimensions] Backend " + b.name() + " failed", e);
    }
  }

  /**
   * Removes a dimension from the registry and from the platform's pack. World data on disk is not
   * deleted. Returns false when the id is unknown.
   */
  public static boolean unregister(String id) {
    synchronized (LOCK) {
      DimensionId key = DimensionId.of(id);
      if (REGISTRY.remove(key) == null) return false;
      DimensionBackend b = backend();
      if (b != null) {
        b.unload(key);
        apply(b);
      }
      return true;
    }
  }

  // ---- lookup ----

  public static Dimension get(String id) {
    synchronized (LOCK) {
      return REGISTRY.get(DimensionId.of(id));
    }
  }

  public static boolean isRegistered(String id) {
    return get(id) != null;
  }

  /** Snapshot of all registered dimensions, in registration order. */
  public static Collection<Dimension> all() {
    synchronized (LOCK) {
      return Collections.unmodifiableList(new ArrayList<>(REGISTRY.values()));
    }
  }

  // ---- live state and teleport ----

  /**
   * State of a dimension on the running platform. {@link DimensionState#LOADED} is the only state
   * that means the server holds a live dimension. A registered definition alone is {@link
   * DimensionState#DEFINED}.
   */
  public static DimensionState state(String id) {
    DimensionBackend b = backend();
    DimensionId key = DimensionId.of(id);
    if (b == null) return DimensionState.UNAVAILABLE;
    DimensionState s = b.state(key);
    if (s == DimensionState.UNAVAILABLE && isRegistered(id) && !(b instanceof UnsupportedBackend))
      return b.capabilities().supports(Capabilities.Feature.LIVE_CREATION)
          ? DimensionState.DEFINED
          : s;
    return s;
  }

  /** True when the server holds this dimension as a live world. */
  public static boolean isLoaded(String id) {
    return state(id) == DimensionState.LOADED;
  }

  /** Why the dimension is unavailable or failed, or null. */
  public static String stateNote(String id) {
    DimensionBackend b = backend();
    return b == null ? null : b.stateNote(DimensionId.of(id));
  }

  /**
   * Teleports a player (platform type, see {@link DimensionBackend#teleport}) into a dimension.
   * Returns false when the dimension is not loaded or the entity type does not fit the platform.
   */
  public static boolean teleport(Object player, String id, double x, double y, double z) {
    DimensionBackend b = backend();
    return b != null && b.teleport(player, DimensionId.of(id), x, y, z);
  }

  /**
   * Teleports a player to the spawn area of a dimension. Use {@code minecraft:overworld} to return.
   */
  public static boolean teleportToSpawn(Object player, String id) {
    DimensionBackend b = backend();
    return b != null && b.teleportToSpawn(player, DimensionId.of(id));
  }

  // ---- lifecycle ----

  /**
   * Closes registration. Later {@link #register} calls throw {@link IllegalStateException}. Call it
   * when your mod finished loading if you want to catch late registrations. Optional.
   */
  public static void freeze() {
    synchronized (LOCK) {
      frozen = true;
    }
  }

  public static boolean isFrozen() {
    synchronized (LOCK) {
      return frozen;
    }
  }

  /**
   * Detects the platform and loads dimensions defined as JSON files. Called by XDLib at startup.
   * Safe to call again. Never throws: a broken file is logged and skipped.
   */
  public static void bootstrap() {
    synchronized (LOCK) {
      if (bootstrapped) return;
      bootstrapped = true;
      try {
        DimensionBackend b = backend();
        if (b != null) loadFromDisk();
      } catch (Throwable t) {
        log.error("[Dimensions] Bootstrap failed", t);
      }
    }
  }

  /**
   * Loads every dimension JSON file from the platform's dimension folder and registers those whose
   * id is not registered yet. Invalid files are logged and skipped. Returns the loaded dimensions.
   */
  public static List<Dimension> loadFromDisk() {
    synchronized (LOCK) {
      DimensionBackend b = backend();
      if (b == null) return Collections.emptyList();
      return loadFrom(b.dimensionConfigDir());
    }
  }

  /** Like {@link #loadFromDisk()} for a given folder. */
  public static List<Dimension> loadFrom(Path dir) {
    DimensionStore.LoadResult r = new DimensionStore(dir).loadAll();
    for (String w : r.warnings) log.warn("[Dimensions] {}", w);
    for (Map.Entry<String, String> e : r.errors.entrySet())
      log.error("[Dimensions] Skipped {}: {}", e.getKey(), e.getValue());
    List<Dimension> loaded = new ArrayList<>();
    synchronized (LOCK) {
      if (frozen) {
        if (!r.dimensions.isEmpty())
          log.warn("[Dimensions] Registration is closed. Dimension files were not loaded.");
        return loaded;
      }
      for (Dimension d : r.dimensions) {
        DimensionId id = d.id();
        if (REGISTRY.containsKey(id)) continue; // Code defined dimension, the file is its snapshot.
        REGISTRY.put(id, d);
        loaded.add(d);
      }
      if (!loaded.isEmpty()) apply(backend());
    }
    if (!loaded.isEmpty()) log.info("[Dimensions] Loaded {} dimension file(s)", loaded.size());
    return loaded;
  }

  /** Writes every registered dimension to the platform's dimension folder. */
  public static void saveAll() throws IOException {
    synchronized (LOCK) {
      DimensionBackend b = backend();
      if (b == null) return;
      DimensionStore store = new DimensionStore(b.dimensionConfigDir());
      for (Dimension d : REGISTRY.values()) store.save(d);
    }
  }

  // ---- export, validate ----

  /**
   * Writes all registered dimensions as a datapack to {@code dir}, for shipping inside a mod jar
   * ({@code src/main/resources}) or a world's {@code datapacks} folder. Works on every platform.
   *
   * @param minecraftVersion target version such as {@code 1.21.1}, or null for the newest known
   * @return warnings found while writing
   */
  public static List<String> exportDatapack(Path dir, String minecraftVersion) throws IOException {
    FormatProfile p =
        minecraftVersion == null ? FormatProfile.latest() : FormatProfile.of(minecraftVersion);
    Pack pack = new DatapackWriter(p).write(all());
    DatapackInstaller.install(dir, pack);
    return pack.warnings;
  }

  /** Checks a dimension without registering it. */
  public static Dimension.Report validate(Dimension d) {
    return DimensionValidator.validate(d);
  }

  // ---- platform ----

  /**
   * Sets the platform backend. Platform modules call this. Dimensions registered earlier are
   * applied to the new backend at once.
   */
  public static void setBackend(DimensionBackend b) {
    synchronized (LOCK) {
      backend = b;
      if (b != null) {
        log.info("[Dimensions] Backend: {} ({})", b.name(), b.capabilities().note());
        if (!REGISTRY.isEmpty()) apply(b);
      }
    }
  }

  /**
   * The active backend, detecting the mod loader on first use. May be null before a Bukkit plugin
   * starts.
   */
  public static DimensionBackend backend() {
    synchronized (LOCK) {
      if (backend == null) {
        DimensionBackend detected = PlatformDetector.detect();
        if (detected != null) {
          backend = detected;
          log.info(
              "[Dimensions] Backend: {} ({})", detected.name(), detected.capabilities().note());
        }
      }
      return backend;
    }
  }

  /** What the active platform supports, or null when no platform is active yet. */
  public static Capabilities capabilities() {
    DimensionBackend b = backend();
    return b == null ? null : b.capabilities();
  }

  /** Clears the registry. For tests. */
  public static void resetForTests() {
    synchronized (LOCK) {
      REGISTRY.clear();
      backend = null;
      frozen = false;
      bootstrapped = false;
    }
  }
}
