package dev.xdpxi.xdlib.api.v7.dimension.platform;

import dev.xdpxi.xdlib.api.v7.dimension.Dimension;
import dev.xdpxi.xdlib.api.v7.dimension.DimensionException;
import dev.xdpxi.xdlib.api.v7.dimension.DimensionId;
import dev.xdpxi.xdlib.api.v7.dimension.datapack.DatapackInstaller;
import dev.xdpxi.xdlib.api.v7.dimension.datapack.DatapackWriter;
import dev.xdpxi.xdlib.api.v7.dimension.datapack.FormatProfile;
import dev.xdpxi.xdlib.api.v7.dimension.datapack.Pack;
import dev.xdpxi.xdlib.api.v7.dimension.platform.Capabilities.Feature;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Properties;

/**
 * Backend for Fabric, NeoForge and Forge. Dimensions are data driven in Minecraft 1.19 and later,
 * so this backend writes a datapack into the world folder. Minecraft creates the dimensions when it
 * loads the world.
 *
 * <p>Where the pack goes:
 *
 * <ul>
 *   <li>Dedicated server: {@code <level-name>/datapacks/xdlib_dimensions}. The name comes from
 *       {@code server.properties}. It is written before the server loads the world.
 *   <li>Client: {@code saves/<each world>/datapacks/xdlib_dimensions}, in every folder that has a
 *       {@code level.dat}. A world that is already open picks it up on the next load.
 *   <li>Export: system property {@code xdlib.dimensions.export=<folder>} also writes the pack
 *       there. Copy it into your mod's resources to ship it inside the jar.
 * </ul>
 *
 * <p>Property {@code xdlib.dimensions.install} chooses {@code auto} (default), {@code server},
 * {@code saves} or {@code none}.
 */
public final class DatapackBackend implements DimensionBackend {
  /** Where to install the datapack. */
  public enum InstallMode {
    AUTO,
    SERVER,
    SAVES,
    NONE;

    public static InstallMode parse(String s) {
      if (s == null) return AUTO;
      for (InstallMode m : values()) if (m.name().equalsIgnoreCase(s.trim())) return m;
      return AUTO;
    }
  }

  private final String loader;
  private final Path gameDir;
  private final boolean dedicatedServer;
  private final FormatProfile profile;
  private final Path configDir;
  private final InstallMode mode;
  private final Path exportDir;

  public DatapackBackend(
      String loader,
      Path gameDir,
      boolean dedicatedServer,
      FormatProfile profile,
      Path configDir,
      InstallMode mode,
      Path exportDir) {
    this.loader = loader;
    this.gameDir = gameDir;
    this.dedicatedServer = dedicatedServer;
    this.profile = profile == null ? FormatProfile.latest() : profile;
    this.configDir = configDir;
    this.mode = mode == null ? InstallMode.AUTO : mode;
    this.exportDir = exportDir;
  }

  @Override
  public String name() {
    return loader;
  }

  @Override
  public Capabilities capabilities() {
    EnumSet<Feature> f =
        EnumSet.of(
            Feature.CUSTOM_BIOMES,
            Feature.SELECTIVE_VANILLA_STRUCTURES,
            Feature.CUSTOM_STRUCTURES,
            Feature.CUSTOM_HEIGHT,
            Feature.COORDINATE_SCALE,
            Feature.SKY_EFFECTS,
            Feature.MULTITHREADED_GENERATION);
    return new Capabilities(
        f,
        "Datapack backend for Minecraft "
            + profile.version
            + ". Dimensions appear when the world loads.");
  }

  @Override
  public Path dimensionConfigDir() {
    return configDir;
  }

  public FormatProfile profile() {
    return profile;
  }

  @Override
  public ApplyReport apply(Collection<Dimension> all) {
    ApplyReport report = new ApplyReport();
    Pack pack;
    try {
      pack = new DatapackWriter(profile).write(all);
    } catch (DimensionException e) {
      report.errors.add(e.getMessage());
      return report;
    }
    report.warnings.addAll(pack.warnings);
    for (Path target : targets(report)) {
      try {
        if (all.isEmpty()) {
          if (DatapackInstaller.uninstall(target)) report.messages.add("Removed pack at " + target);
          continue;
        }
        DatapackInstaller.Result r = DatapackInstaller.install(target, pack);
        report.messages.add(
            "Datapack at "
                + target
                + ": "
                + r.written
                + " written, "
                + r.unchanged
                + " unchanged, "
                + r.removed
                + " removed");
        if (r.changed()) report.restartRequired = true;
      } catch (IOException | DimensionException e) {
        report.errors.add("Cannot install datapack at " + target + ": " + e.getMessage());
      }
    }
    return report;
  }

  @Override
  public boolean unload(DimensionId id) {
    return false; // Datapack dimensions cannot be unloaded while the world is open.
  }

  private List<Path> targets(ApplyReport report) {
    List<Path> out = new ArrayList<>();
    if (exportDir != null) out.add(exportDir);
    InstallMode m =
        mode == InstallMode.AUTO
            ? (dedicatedServer ? InstallMode.SERVER : InstallMode.SAVES)
            : mode;
    if (m == InstallMode.SERVER) {
      out.add(
          gameDir.resolve(levelName()).resolve("datapacks").resolve(DatapackInstaller.PACK_NAME));
    } else if (m == InstallMode.SAVES) {
      Path saves = gameDir.resolve("saves");
      if (Files.isDirectory(saves)) {
        try (DirectoryStream<Path> s = Files.newDirectoryStream(saves)) {
          for (Path w : s)
            if (Files.isRegularFile(w.resolve("level.dat")))
              out.add(w.resolve("datapacks").resolve(DatapackInstaller.PACK_NAME));
        } catch (IOException e) {
          report.errors.add("Cannot list " + saves + ": " + e.getMessage());
        }
      }
    }
    if (out.isEmpty() && m != InstallMode.NONE)
      report.messages.add(
          "No world to install into yet. Use -Dxdlib.dimensions.export=<folder> to write the pack.");
    return out;
  }

  /** The level folder of a dedicated server. */
  String levelName() {
    Path props = gameDir.resolve("server.properties");
    if (Files.isRegularFile(props)) {
      try {
        Properties p = new Properties();
        p.load(
            new java.io.StringReader(
                new String(Files.readAllBytes(props), StandardCharsets.UTF_8)));
        String n = p.getProperty("level-name");
        if (n != null && !n.trim().isEmpty()) return n.trim();
      } catch (IOException | RuntimeException ignored) {
        // Fall through to the default.
      }
    }
    return "world";
  }
}
