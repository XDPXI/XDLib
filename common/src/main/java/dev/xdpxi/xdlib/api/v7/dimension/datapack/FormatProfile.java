package dev.xdpxi.xdlib.api.v7.dimension.datapack;

import dev.xdpxi.xdlib.api.v7.dimension.DimensionException;

/**
 * The data format of one range of Minecraft versions. Datapack JSON changed between releases. A
 * profile holds the few switches the writer needs.
 */
public final class FormatProfile {
  /** Oldest supported version. */
  public static final McVersion MIN = new McVersion(1, 19, 3);

  /**
   * Newest version whose format this library knows. Later versions use this format, best effort.
   */
  /**
   * First version whose data format this library cannot write. Minecraft 26.3 flattened feature
   * configs, changed block state and noise JSON and reworked biomes.
   */
  public static final McVersion UNSUPPORTED_FROM = new McVersion(26, 3, 0);

  public static final McVersion NEWEST_KNOWN = new McVersion(26, 2, 0);

  public final McVersion version;
  public final int packFormat;

  /** Biome uses {@code has_precipitation} (true) instead of {@code precipitation} (false). */
  public final boolean hasPrecipitationFlag;

  /** Int providers are flat objects (true) instead of wrapped in {@code value} (false). */
  public final boolean flatIntProviders;

  /** Biome {@code carvers} is a list (true) instead of an object with {@code air} (false). */
  public final boolean carversAsList;

  /** Pack metadata uses {@code min_format} and {@code max_format} (1.21.9 and later). */
  public final boolean minMaxFormat;

  /** Noise router needs {@code preliminary_surface_level} (1.21.9 and later). */
  public final boolean preliminarySurfaceLevel;

  /** Dimension type needs {@code has_ender_dragon_fight} (26.1 and later). */
  public final boolean dragonFightField;

  /** {@code random_patch} is gone, patches use placement modifiers (26.1 and later). */
  public final boolean patchAsPlacement;

  /** Trees use {@code below_trunk_provider}, lakes use block predicates (26.2 and later). */
  public final boolean belowTrunkAndLakePredicates;

  /** True when the version is newer than {@link #NEWEST_KNOWN}. Output may need changes. */
  public final boolean bestEffort;

  private FormatProfile(McVersion v) {
    this.version = v;
    boolean newer = v.compareTo(NEWEST_KNOWN) > 0;
    this.bestEffort = newer;
    McVersion eff = newer ? NEWEST_KNOWN : v;
    this.hasPrecipitationFlag = eff.atLeast(1, 19, 4);
    this.flatIntProviders = eff.atLeast(1, 20, 5);
    this.carversAsList = eff.atLeast(1, 21, 2);
    this.packFormat = packFormat(eff);
    this.dragonFightField = eff.atLeast(26, 1, 0);
    this.patchAsPlacement = eff.atLeast(26, 1, 0);
    this.belowTrunkAndLakePredicates = eff.atLeast(26, 2, 0);
    this.minMaxFormat = eff.atLeast(1, 21, 9);
    this.preliminarySurfaceLevel = eff.atLeast(1, 21, 9);
  }

  public static FormatProfile of(McVersion v) {
    if (v.compareTo(MIN) < 0)
      throw new DimensionException(
          "Minecraft "
              + v
              + " has no data driven dimensions this library can write (needs 1.19.3+)");
    if (v.compareTo(UNSUPPORTED_FROM) >= 0)
      throw new DimensionException(
          "Minecraft "
              + v
              + " uses a datapack format newer than this library can write (supported up to 26.2.x)");
    return new FormatProfile(v);
  }

  public static FormatProfile of(String version) {
    return of(McVersion.parse(version));
  }

  /** Profile for {@link #NEWEST_KNOWN}. Used when the game version cannot be detected. */
  public static FormatProfile latest() {
    return new FormatProfile(NEWEST_KNOWN);
  }

  private static int packFormat(McVersion v) {
    if (v.atLeast(26, 4, 0)) return 129;
    if (v.atLeast(26, 3, 0)) return 121;
    if (v.atLeast(26, 2, 0)) return 107;
    if (v.atLeast(26, 1, 0)) return 101;
    if (v.atLeast(1, 21, 11)) return 94;
    if (v.atLeast(1, 21, 9)) return 88;
    if (v.atLeast(1, 21, 7)) return 81;
    if (v.atLeast(1, 21, 6)) return 80;
    if (v.atLeast(1, 21, 5)) return 71;
    if (v.atLeast(1, 21, 4)) return 61;
    if (v.atLeast(1, 21, 2)) return 57;
    if (v.atLeast(1, 21, 0)) return 48;
    if (v.atLeast(1, 20, 5)) return 41;
    if (v.atLeast(1, 20, 3)) return 26;
    if (v.atLeast(1, 20, 2)) return 18;
    if (v.atLeast(1, 20, 0)) return 15;
    if (v.atLeast(1, 19, 4)) return 12;
    return 10;
  }
}
