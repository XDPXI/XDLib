package dev.xdpxi.xdlib.api.v7.dimension.worldgen;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * World generation settings of a dimension. Start from a {@link WorldGenPreset} and override single
 * sections.
 *
 * <ul>
 *   <li>{@link #noise}, {@link #surface}, {@link #caves} and {@link #fluids} edit the preset
 *       defaults in place.
 *   <li>{@link #biomes} edits the preset biomes. Call {@code clear()} inside to start empty.
 *   <li>{@link #features} and {@link #structures} replace the preset defaults the first time you
 *       call them. Add what you want inside.
 * </ul>
 *
 * <p>A preset with no override keeps the exact vanilla generator on datapack backends. As soon as a
 * section changes, that section is generated from this configuration.
 */
public class WorldGen {
  public WorldGenPreset preset = WorldGenPreset.CUSTOM;

  /** World seed for native backends. Null uses the world seed. Datapack backends always use it. */
  public Long seed;

  public NoiseConfig noise = new NoiseConfig();
  public SurfaceConfig surface = new SurfaceConfig();
  public CaveConfig caves = new CaveConfig();
  public FluidConfig fluids = new FluidConfig();
  public BiomeConfig biomes = new BiomeConfig();
  public FeaturesConfig features = new FeaturesConfig();
  public StructuresConfig structures = new StructuresConfig();

  /**
   * Names of the sections you changed: noise, surface, caves, fluids, biomes, features, structures.
   */
  public List<String> touched = new ArrayList<>();

  public WorldGen() {}

  /** Creates generation settings from a preset. */
  public static WorldGen preset(WorldGenPreset preset) {
    WorldGen g = new WorldGen();
    Presets.apply(g, preset);
    return g;
  }

  /** Plain configurable generation. Same as {@code preset(CUSTOM)}. */
  public static WorldGen custom() {
    return preset(WorldGenPreset.CUSTOM);
  }

  public WorldGen seed(long v) {
    seed = v;
    return this;
  }

  public WorldGen noise(Consumer<NoiseConfig> c) {
    touch("noise");
    c.accept(noise);
    return this;
  }

  public WorldGen surface(Consumer<SurfaceConfig> c) {
    touch("surface");
    c.accept(surface);
    return this;
  }

  public WorldGen caves(Consumer<CaveConfig> c) {
    touch("caves");
    c.accept(caves);
    return this;
  }

  public WorldGen fluids(Consumer<FluidConfig> c) {
    touch("fluids");
    c.accept(fluids);
    return this;
  }

  public WorldGen biomes(Consumer<BiomeConfig> c) {
    touch("biomes");
    c.accept(biomes);
    return this;
  }

  public WorldGen features(Consumer<FeaturesConfig> c) {
    if (!touched.contains("features")) features = new FeaturesConfig(preset);
    touch("features");
    c.accept(features);
    return this;
  }

  public WorldGen structures(Consumer<StructuresConfig> c) {
    if (!touched.contains("structures")) structures = new StructuresConfig(preset);
    touch("structures");
    c.accept(structures);
    return this;
  }

  private void touch(String section) {
    if (!touched.contains(section)) touched.add(section);
  }

  /** True when the terrain shape (noise, surface, caves, fluids) was changed from the preset. */
  public boolean terrainCustomized() {
    return preset == WorldGenPreset.CUSTOM
        || touched.contains("noise")
        || touched.contains("surface")
        || touched.contains("caves")
        || touched.contains("fluids");
  }

  /** True when biomes or features were changed, so the dimension needs its own biomes. */
  public boolean biomesCustomized() {
    return preset == WorldGenPreset.CUSTOM
        || touched.contains("biomes")
        || touched.contains("features")
        || terrainCustomized();
  }

  /** True when the dimension uses the vanilla generator unchanged. */
  public boolean isVanilla() {
    return preset != WorldGenPreset.CUSTOM
        && !terrainCustomized()
        && !touched.contains("biomes")
        && !touched.contains("features");
  }
}
