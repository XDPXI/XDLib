package dev.xdpxi.xdlib.gradle;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * All targets that XDLib supports. To add a Minecraft version, add one line here. {@code
 * CatalogTest} fails when this list and the XDLib modules do not agree.
 */
public final class Catalog {
  /**
   * XDLib release that mods depend on by default: the release of this plugin. A plugin that was not
   * released, for example a SNAPSHOT, uses the last known release.
   */
  public static final String DEFAULT_XDLIB_VERSION = defaultXdlibVersion();

  private static final String FABRIC_LOADER = "0.19.5";

  private static final List<Target> ALL = new ArrayList<>();

  static {
    // Forge
    forge("1.7.10", Toolchain.RETROFUTURA, 8, "10.13.4.1614");
    forge("1.12.2", Toolchain.RETROFUTURA, 8, "14.23.5.2847");
    forge("1.16.5", Toolchain.FORGE_GRADLE5, 8, "36.2.42");
    forge("1.19.2 1.19.1", Toolchain.LEGACY_FORGE, 17, "43.5.2");
    forge("1.19.4", Toolchain.LEGACY_FORGE, 17, "45.4.5");
    forge("1.20.1 1.20", Toolchain.LEGACY_FORGE, 17, "47.4.0");

    // NeoForge
    neoforge("1.20.4", 17, "20.4.251");
    neoforge("1.20.6 1.20.5", 21, "20.6.139");
    neoforge("1.21.1 1.21", 21, "21.1.233");
    neoforge("1.21.4", 21, "21.4.157");
    neoforge("1.21.8 1.21.6 1.21.7", 21, "21.8.53");
    neoforge("1.21.10 1.21.9", 21, "21.10.64");
    neoforge("1.21.11", 21, "21.11.42");
    neoforge("26.1 26.1.1 26.1.2", 25, "26.1.2.94");
    neoforge("26.2", 25, "26.2.0.52-beta");
    neoforge("26.3", 25, "26.3.0.103");
    neoforge("26.4 26.4.1", 25, "26.4.0.0-beta");

    // Fabric with Yarn names
    fabric("1.19.2 1.19.1", 17, "1.19.2+build.28", "0.77.0+1.19.2");
    fabric("1.19.4", 17, "1.19.4+build.2", "0.87.2+1.19.4");
    fabric("1.20.1 1.20", 17, "1.20.1+build.10", "0.92.11+1.20.1");
    fabric("1.20.4", 17, "1.20.4+build.3", "0.97.3+1.20.4");
    fabric("1.20.6 1.20.5", 21, "1.20.6+build.3", "0.100.8+1.20.6");
    fabric("1.21.1 1.21", 21, "1.21.1+build.3", "0.116.15+1.21.1");
    fabric("1.21.4", 21, "1.21.4+build.8", "0.119.4+1.21.4");
    fabric("1.21.8 1.21.6 1.21.7", 21, "1.21.8+build.1", "0.136.1+1.21.8");
    fabric("1.21.10 1.21.9", 21, "1.21.10+build.3", "0.138.4+1.21.10");
    fabric("1.21.11", 21, "1.21.11+build.4", "0.141.6+1.21.11");
    // Fabric for unobfuscated Minecraft
    fabric("26.1 26.1.1 26.1.2", 25, "", "0.155.2+26.1.2");
    fabric("26.2", 25, "", "0.156.0+26.2");
    fabric("26.3", 25, "", "0.166.2+26.3");
    fabric("26.4 26.4.1", 25, "", "0.169.2+26.4");

    // Server and proxy plugins. The version is the platform API to compile against.
    plugin(Loader.BUKKIT, Toolchain.BUKKIT, "1.21.11", 17, "1.21.11-R0.1-SNAPSHOT");
    plugin(Loader.BUNGEECORD, Toolchain.BUNGEECORD, "1.21", 17, "1.21-R0.4");
    plugin(Loader.VELOCITY, Toolchain.VELOCITY, "4.4.1", 25, "4.4.1");
  }

  private Catalog() {}

  private static String defaultXdlibVersion() {
    String own = Catalog.class.getPackage().getImplementationVersion();
    return own == null || own.endsWith("-SNAPSHOT") ? "7.4.1" : own;
  }

  private static void forge(String versions, Toolchain toolchain, int java, String forge) {
    add(Loader.FORGE, versions, toolchain, java, forge, "", "");
  }

  private static void neoforge(String versions, int java, String neoForge) {
    add(Loader.NEOFORGE, versions, Toolchain.NEOFORGE, java, neoForge, "", "");
  }

  private static void fabric(String versions, int java, String yarn, String fabricApi) {
    Toolchain toolchain = yarn.isEmpty() ? Toolchain.LOOM : Toolchain.LOOM_REMAP;
    // The Fabric API of 26.4 needs Fabric Loader 0.20.
    String loader = versions.startsWith("26.4") ? "0.20.1" : FABRIC_LOADER;
    add(Loader.FABRIC, versions, toolchain, java, loader, yarn, fabricApi);
  }

  private static void plugin(
      Loader loader, Toolchain toolchain, String version, int java, String api) {
    add(loader, version, toolchain, java, api, "", "");
  }

  /** The first word of {@code versions} names the XDLib module. The others are also accepted. */
  private static void add(
      Loader loader,
      String versions,
      Toolchain toolchain,
      int java,
      String platform,
      String mappings,
      String fabricApi) {
    List<String> words = List.of(versions.split(" "));
    List<String> sorted = words.stream().sorted(Catalog::compareVersions).toList();
    ALL.add(
        new Target(
            loader, words.get(0), sorted, toolchain, java, platform, mappings, fabricApi));
  }

  static int compareVersions(String a, String b) {
    String[] left = a.split("\\.");
    String[] right = b.split("\\.");
    for (int i = 0; i < Math.max(left.length, right.length); i++) {
      int x = i < left.length ? Integer.parseInt(left[i]) : 0;
      int y = i < right.length ? Integer.parseInt(right[i]) : 0;
      if (x != y) {
        return Integer.compare(x, y);
      }
    }
    return 0;
  }

  public static List<Target> all() {
    return List.copyOf(ALL);
  }

  public static List<Target> of(Loader loader) {
    return ALL.stream().filter(t -> t.loader() == loader).toList();
  }

  /**
   * Finds the target for a loader and Minecraft version.
   *
   * @throws IllegalArgumentException if XDLib does not support the combination
   */
  public static Target find(Loader loader, String minecraft) {
    for (Target target : ALL) {
      if (target.loader() == loader && target.minecraft().equals(minecraft)) {
        return target;
      }
    }
    StringBuilder message =
        new StringBuilder("XDLib does not support " + loader.id() + " " + minecraft + ".");
    for (Target target : of(loader)) {
      if (target.gameVersions().contains(minecraft)) {
        message
            .append(" The ")
            .append(target.id())
            .append(" target also runs on ")
            .append(minecraft)
            .append(". Use ")
            .append(loader.id())
            .append("(\"")
            .append(target.minecraft())
            .append("\").");
      }
    }
    message
        .append(" Supported ")
        .append(loader.id())
        .append(" versions: ")
        .append(of(loader).stream().map(Target::minecraft).collect(Collectors.joining(", ")))
        .append('.');
    List<String> others =
        ALL.stream()
            .filter(t -> t.minecraft().equals(minecraft) && t.loader() != loader)
            .map(t -> t.loader().id())
            .toList();
    if (!others.isEmpty()) {
      message
          .append(" Loaders that support ")
          .append(minecraft)
          .append(": ")
          .append(String.join(", ", others))
          .append('.');
    }
    throw new IllegalArgumentException(message.toString());
  }
}
