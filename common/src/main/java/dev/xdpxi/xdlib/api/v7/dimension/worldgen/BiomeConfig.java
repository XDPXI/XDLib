package dev.xdpxi.xdlib.api.v7.dimension.worldgen;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Biomes of a dimension and how they spread over the terrain. */
public class BiomeConfig {
  public List<BiomeDef> biomes = new ArrayList<>();

  /** Stretches the climate noise. 2 makes every biome twice as wide. */
  public double climateScale = 1.0;

  /** Base climate noise frequency in cycles per block, before the scale. */
  public double climateFrequency = 0.0015;

  public BiomeConfig climateScale(double v) {
    climateScale = v;
    return this;
  }

  public BiomeConfig climateFrequency(double v) {
    climateFrequency = v;
    return this;
  }

  public BiomeConfig add(BiomeDef b) {
    biomes.add(b);
    return this;
  }

  public BiomeConfig add(String id, Consumer<BiomeDef> c) {
    BiomeDef b = BiomeDef.of(id);
    c.accept(b);
    biomes.add(b);
    return this;
  }

  /** Removes all biomes. Add your own after this. */
  public BiomeConfig clear() {
    biomes.clear();
    return this;
  }

  public BiomeConfig remove(String id) {
    biomes.removeIf(b -> id.equals(b.id));
    return this;
  }

  public BiomeDef get(String id) {
    for (BiomeDef b : biomes) if (id.equals(b.id)) return b;
    return null;
  }
}
