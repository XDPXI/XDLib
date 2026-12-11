package dev.xdpxi.xdlib.api.v7.fabric;

import java.util.Optional;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.VersionParsingException;

/**
 * Version checks for mods loaded by Fabric Loader (and Quilt, through its Fabric compatibility
 * layer). Intended for Mixin plugins and other code that decides what to enable from the installed
 * mod versions.
 *
 * <p>Only load this class where Fabric Loader is present.
 */
public final class FabricMods {
  private FabricMods() {}

  public static boolean isLoaded(String modId) {
    return FabricLoader.getInstance().isModLoaded(modId);
  }

  /** Installed version of a mod, or empty when it is not loaded. */
  public static Optional<Version> version(String modId) {
    return FabricLoader.getInstance().getModContainer(modId).map(c -> c.getMetadata().getVersion());
  }

  /** Version string of a mod, for display. Empty when the mod is not loaded. */
  public static Optional<String> versionString(String modId) {
    return version(modId).map(Version::getFriendlyString);
  }

  /** Installed Minecraft version. */
  public static Optional<Version> minecraftVersion() {
    return version("minecraft");
  }

  /**
   * Parses a Fabric version string.
   *
   * @throws IllegalArgumentException when the text is not a valid version
   */
  public static Version parse(String version) {
    try {
      return Version.parse(version);
    } catch (VersionParsingException e) {
      throw new IllegalArgumentException("Invalid version: " + version, e);
    }
  }

  /** True when the mod is loaded and its version is {@code >= min}. */
  public static boolean isAtLeast(String modId, String min) {
    Version bound = parse(min);
    return version(modId).map(v -> v.compareTo(bound) >= 0).orElse(false);
  }

  /** True when the mod is loaded and its version is {@code > version}. */
  public static boolean isAfter(String modId, String version) {
    Version bound = parse(version);
    return version(modId).map(v -> v.compareTo(bound) > 0).orElse(false);
  }

  /** True when the mod is loaded and its version equals {@code version}. */
  public static boolean isExactly(String modId, String version) {
    Version bound = parse(version);
    return version(modId).map(v -> v.compareTo(bound) == 0).orElse(false);
  }

  /** True when the mod is loaded and {@code min <= version < maxExclusive}. */
  public static boolean isInRange(String modId, String min, String maxExclusive) {
    Version lo = parse(min);
    Version hi = parse(maxExclusive);
    return version(modId).map(v -> v.compareTo(lo) >= 0 && v.compareTo(hi) < 0).orElse(false);
  }
}
