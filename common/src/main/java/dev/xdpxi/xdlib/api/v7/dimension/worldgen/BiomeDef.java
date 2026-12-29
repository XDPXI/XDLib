package dev.xdpxi.xdlib.api.v7.dimension.worldgen;

import java.util.ArrayList;
import java.util.List;

/**
 * A biome of a dimension. An id without a namespace, such as {@code "plains"}, becomes a biome in
 * the dimension's own namespace when the dimension is built. Datapack backends write a real biome
 * for it. Native backends (Bukkit) cannot add biomes, so they show {@link #visualBiome} and use
 * this definition for terrain, surface and features.
 */
public class BiomeDef {
  public enum Precipitation {
    NONE,
    RAIN,
    SNOW
  }

  public String id;
  public String displayName;

  /** Real biome temperature. 0.15 and below snows. About 0.8 is temperate. */
  public double temperature = 0.8;

  /** Real biome downfall, 0 to 1. */
  public double downfall = 0.4;

  public Precipitation precipitation = Precipitation.RAIN;

  /** Vanilla biome shown by native platforms. Also used for their own mob spawns. */
  public String visualBiome = "minecraft:plains";

  public Integer skyColor;
  public Integer fogColor;
  public Integer waterColor;
  public Integer waterFogColor;
  public Integer grassColor;
  public Integer foliageColor;

  /** Climate placement. Each value runs from -1 to 1. */
  public ClimateRange temperatureRange = new ClimateRange();

  public ClimateRange humidityRange = new ClimateRange();
  public ClimateRange continentalnessRange = new ClimateRange();
  public ClimateRange erosionRange = new ClimateRange();
  public ClimateRange weirdnessRange = new ClimateRange();

  /** Larger values make the biome win more often when climates tie. */
  public double rarityOffset = 0.0;

  /** Added to the terrain surface height inside this biome. Native backends only. */
  public double heightOffset = 0.0;

  /**
   * Own top block, filler block and rules, or null to use the dimension surface. Other surface
   * fields (stone, deep, bedrock, depth, underwater) always come from the dimension.
   */
  public SurfaceConfig surface;

  /** Extra features for this biome only, or null. */
  public FeaturesConfig features;

  public List<SpawnEntry> spawns = new ArrayList<>();

  public static BiomeDef of(String id) {
    BiomeDef b = new BiomeDef();
    b.id = id;
    return b;
  }

  public BiomeDef displayName(String v) {
    displayName = v;
    return this;
  }

  public BiomeDef temperature(double v) {
    temperature = v;
    return this;
  }

  public BiomeDef downfall(double v) {
    downfall = v;
    return this;
  }

  public BiomeDef precipitation(Precipitation v) {
    precipitation = v;
    return this;
  }

  public BiomeDef visualBiome(String v) {
    visualBiome = v;
    return this;
  }

  public BiomeDef colors(Integer sky, Integer fog, Integer water, Integer waterFog) {
    skyColor = sky;
    fogColor = fog;
    waterColor = water;
    waterFogColor = waterFog;
    return this;
  }

  public BiomeDef plantColors(Integer grass, Integer foliage) {
    grassColor = grass;
    foliageColor = foliage;
    return this;
  }

  public BiomeDef temperatureRange(double min, double max) {
    temperatureRange = new ClimateRange(min, max);
    return this;
  }

  public BiomeDef humidityRange(double min, double max) {
    humidityRange = new ClimateRange(min, max);
    return this;
  }

  public BiomeDef continentalnessRange(double min, double max) {
    continentalnessRange = new ClimateRange(min, max);
    return this;
  }

  public BiomeDef erosionRange(double min, double max) {
    erosionRange = new ClimateRange(min, max);
    return this;
  }

  public BiomeDef weirdnessRange(double min, double max) {
    weirdnessRange = new ClimateRange(min, max);
    return this;
  }

  public BiomeDef heightOffset(double v) {
    heightOffset = v;
    return this;
  }

  public BiomeDef surface(SurfaceConfig v) {
    surface = v;
    return this;
  }

  public BiomeDef features(FeaturesConfig v) {
    features = v;
    return this;
  }

  public BiomeDef spawn(SpawnEntry e) {
    spawns.add(e);
    return this;
  }
}
