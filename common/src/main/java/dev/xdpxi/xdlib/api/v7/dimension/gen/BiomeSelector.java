package dev.xdpxi.xdlib.api.v7.dimension.gen;

import dev.xdpxi.xdlib.api.v7.dimension.worldgen.BiomeConfig;
import dev.xdpxi.xdlib.api.v7.dimension.worldgen.BiomeDef;
import dev.xdpxi.xdlib.api.v7.dimension.worldgen.NoiseLayer;
import dev.xdpxi.xdlib.api.v7.dimension.worldgen.NoiseType;
import java.util.List;

/** Picks the biome at a position from climate noise. Matches Minecraft's multi noise rule. */
public final class BiomeSelector {
  /** Number of climate axes: temperature, humidity, continentalness, erosion, weirdness. */
  public static final int AXES = 5;

  private final List<BiomeDef> biomes;
  private final LayerNoise[] noise = new LayerNoise[AXES];

  public BiomeSelector(BiomeConfig cfg, long worldSeed) {
    this.biomes = cfg.biomes;
    for (int i = 0; i < AXES; i++) {
      NoiseLayer l = climateLayer(cfg, i);
      noise[i] = new LayerNoise(l, 1.0, worldSeed);
    }
  }

  /** The noise layer used for a climate axis. Also used by the datapack writer. */
  public static NoiseLayer climateLayer(BiomeConfig cfg, int axis) {
    NoiseLayer l = new NoiseLayer();
    l.type = NoiseType.PERLIN;
    l.frequency = cfg.climateFrequency / cfg.climateScale;
    l.octaves = 2;
    l.persistence = 0.5;
    l.seedOffset = 700 + axis;
    return l;
  }

  public double[] climate(double x, double z) {
    double[] c = new double[AXES];
    for (int i = 0; i < AXES; i++) c[i] = noise[i].sample(x, 0, z) * 1.6;
    return c;
  }

  public BiomeDef pick(double x, double z) {
    if (biomes.size() == 1) return biomes.get(0);
    double[] c = climate(x, z);
    BiomeDef best = biomes.get(0);
    double bestScore = Double.MAX_VALUE;
    for (BiomeDef b : biomes) {
      double d = 0;
      d += sq(b.temperatureRange.distance(c[0]));
      d += sq(b.humidityRange.distance(c[1]));
      d += sq(b.continentalnessRange.distance(c[2]));
      d += sq(b.erosionRange.distance(c[3]));
      d += sq(b.weirdnessRange.distance(c[4]));
      d -= b.rarityOffset * 0.01;
      if (d < bestScore) {
        bestScore = d;
        best = b;
      }
    }
    return best;
  }

  private static double sq(double v) {
    return v * v;
  }
}
