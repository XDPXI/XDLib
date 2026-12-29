package dev.xdpxi.xdlib.api.v7.dimension;

/**
 * Environment properties of a dimension. Mirrors Minecraft's dimension type. Create with {@link
 * #of(Base)} to start from the Overworld, Nether or End defaults.
 */
public class DimensionType {
  public enum Base {
    OVERWORLD,
    NETHER,
    END,
    CUSTOM
  }

  public Base base = Base.OVERWORLD;

  /** Compasses and clocks work, and phantoms and nether portals follow natural rules. */
  public boolean natural = true;

  /** Water evaporates and lava flows fast. */
  public boolean ultrawarm = false;

  public boolean hasSkylight = true;
  public boolean hasCeiling = false;
  public boolean piglinSafe = false;
  public boolean bedWorks = true;
  public boolean respawnAnchorWorks = false;
  public boolean hasRaids = true;

  /** Nether portal ratio. The Nether uses 8. */
  public double coordinateScale = 1.0;

  /** Minimum light level, 0 to 1. The Nether uses 0.1. */
  public double ambientLight = 0.0;

  public int minY = -64;

  /** Total build height. Multiple of 16, at most 4064. */
  public int height = 384;

  /** Highest y that chorus fruit and portals can reach. */
  public int logicalHeight = 384;

  /** Block tag of blocks that burn forever. */
  public String infiniburn = "#minecraft:infiniburn_overworld";

  /**
   * Sky renderer: {@code minecraft:overworld}, {@code minecraft:the_nether} or {@code
   * minecraft:the_end}.
   */
  public String effects = "minecraft:overworld";

  /** Hostile mobs spawn at or below this light level (0 to 15). */
  public int monsterSpawnLightLevel = 7;

  public int monsterSpawnBlockLightLimit = 0;

  public static DimensionType of(Base base) {
    DimensionType t = new DimensionType();
    t.base = base;
    switch (base) {
      case NETHER:
        t.natural = false;
        t.ultrawarm = true;
        t.hasSkylight = false;
        t.hasCeiling = true;
        t.piglinSafe = true;
        t.bedWorks = false;
        t.respawnAnchorWorks = true;
        t.hasRaids = false;
        t.coordinateScale = 8.0;
        t.ambientLight = 0.1;
        t.minY = 0;
        t.height = 256;
        t.logicalHeight = 128;
        t.infiniburn = "#minecraft:infiniburn_nether";
        t.effects = "minecraft:the_nether";
        break;
      case END:
        t.natural = false;
        t.hasSkylight = false;
        t.bedWorks = false;
        t.minY = 0;
        t.height = 256;
        t.logicalHeight = 256;
        t.infiniburn = "#minecraft:infiniburn_end";
        t.effects = "minecraft:the_end";
        break;
      default:
        break;
    }
    return t;
  }

  public DimensionType natural(boolean v) {
    natural = v;
    return this;
  }

  public DimensionType ultrawarm(boolean v) {
    ultrawarm = v;
    return this;
  }

  public DimensionType skylight(boolean v) {
    hasSkylight = v;
    return this;
  }

  public DimensionType ceiling(boolean v) {
    hasCeiling = v;
    return this;
  }

  public DimensionType piglinSafe(boolean v) {
    piglinSafe = v;
    return this;
  }

  public DimensionType bedWorks(boolean v) {
    bedWorks = v;
    return this;
  }

  public DimensionType respawnAnchorWorks(boolean v) {
    respawnAnchorWorks = v;
    return this;
  }

  public DimensionType raids(boolean v) {
    hasRaids = v;
    return this;
  }

  public DimensionType coordinateScale(double v) {
    coordinateScale = v;
    return this;
  }

  public DimensionType ambientLight(double v) {
    ambientLight = v;
    return this;
  }

  /** Sets the vertical range. {@code height} must be a multiple of 16. */
  public DimensionType heightRange(int minY, int height) {
    this.minY = minY;
    this.height = height;
    if (logicalHeight > height) logicalHeight = height;
    return this;
  }

  public DimensionType logicalHeight(int v) {
    logicalHeight = v;
    return this;
  }

  public DimensionType infiniburn(String v) {
    infiniburn = v;
    return this;
  }

  public DimensionType effects(String v) {
    effects = v;
    return this;
  }

  public DimensionType monsterSpawnLightLevel(int v) {
    monsterSpawnLightLevel = v;
    return this;
  }
}
