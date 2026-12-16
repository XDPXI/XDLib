package dev.xdpxi.xdlib.dimension;

import dev.xdpxi.xdlib.api.v7.dimension.Dimension;
import dev.xdpxi.xdlib.api.v7.dimension.gen.NativeFeatures;
import dev.xdpxi.xdlib.api.v7.dimension.gen.TerrainSampler;

/**
 * Builds the terrain sampler once the world seed is known and shares it between the chunk
 * generator, the biome provider and the populators of one world.
 */
final class SamplerHolder {
  private final Dimension dimension;
  private volatile TerrainSampler sampler;
  private volatile NativeFeatures features;
  private volatile long seed;

  SamplerHolder(Dimension dimension) {
    this.dimension = dimension;
  }

  Dimension dimension() {
    return dimension;
  }

  TerrainSampler sampler(long worldSeed) {
    TerrainSampler s = sampler;
    if (s == null) {
      synchronized (this) {
        s = sampler;
        if (s == null) {
          seed = worldSeed;
          s = new TerrainSampler(dimension, worldSeed);
          features = new NativeFeatures(dimension, s, worldSeed);
          sampler = s;
        }
      }
    }
    return s;
  }

  NativeFeatures features(long worldSeed) {
    sampler(worldSeed);
    return features;
  }

  long seed() {
    return dimension.worldGen.seed != null ? dimension.worldGen.seed : seed;
  }
}
