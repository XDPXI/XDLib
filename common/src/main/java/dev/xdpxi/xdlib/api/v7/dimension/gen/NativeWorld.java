package dev.xdpxi.xdlib.api.v7.dimension.gen;

import dev.xdpxi.xdlib.api.v7.dimension.Dimension;
import dev.xdpxi.xdlib.api.v7.dimension.worldgen.FluidConfig;

/**
 * Everything a native (code driven) chunk generator needs for one dimension: the terrain sampler,
 * the feature placer and the seed. Loader modules build one per dimension and call it from their
 * own chunk generator. It holds no Minecraft types.
 */
public final class NativeWorld {
  private final Dimension dimension;
  private final long seed;
  private final TerrainSampler sampler;
  private final NativeFeatures features;

  public NativeWorld(Dimension dimension, long worldSeed) {
    this.dimension = dimension;
    this.seed = dimension.worldGen.seed != null ? dimension.worldGen.seed : worldSeed;
    this.sampler = new TerrainSampler(dimension, worldSeed);
    this.features = new NativeFeatures(dimension, sampler, worldSeed);
  }

  public Dimension dimension() {
    return dimension;
  }

  /** The seed in use: the dimension seed when set, else the world seed. */
  public long seed() {
    return seed;
  }

  public TerrainSampler sampler() {
    return sampler;
  }

  public NativeFeatures features() {
    return features;
  }

  public int minY() {
    return dimension.type.minY;
  }

  public int maxY() {
    return dimension.type.minY + dimension.type.height;
  }

  /**
   * Finds dry land near the origin. Returns {x, y, z} with y the first free block above the
   * ground, or {0, seaLevel, 0} style fallback when nothing fits.
   */
  public int[] findSpawn() {
    FluidConfig fc = dimension.worldGen.fluids;
    int step = 16;
    for (int r = 0; r <= 24; r++) {
      for (int dx = -r; dx <= r; dx++) {
        for (int dz = -r; dz <= r; dz++) {
          if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
          int x = dx * step, z = dz * step;
          int y = sampler.surfaceY(x, z);
          if (y >= minY() && y + 1 >= fc.seaLevel && y + 3 < maxY()) return new int[] {x, y + 1, z};
        }
      }
    }
    return new int[] {0, Math.max(minY() + 1, Math.min(fc.seaLevel, maxY() - 4)), 0};
  }

  /**
   * Returns a copy of {@code d} limited to a height range the platform can store. Old Minecraft
   * versions only have y 0 to 255. The registered definition is not changed.
   */
  public static Dimension withHeightLimit(Dimension d, int minY, int height) {
    if (d.type.minY >= minY && d.type.minY + d.type.height <= minY + height) return d;
    Dimension c = d.copy();
    c.type.minY = minY;
    c.type.height = height;
    c.type.logicalHeight = Math.min(c.type.logicalHeight, height);
    Double max = c.worldGen.noise.maxHeight;
    if (max != null && max > minY + height) c.worldGen.noise.maxHeight = (double) (minY + height);
    Double min = c.worldGen.noise.minHeight;
    if (min != null && min < minY) c.worldGen.noise.minHeight = (double) minY;
    return c;
  }
}
