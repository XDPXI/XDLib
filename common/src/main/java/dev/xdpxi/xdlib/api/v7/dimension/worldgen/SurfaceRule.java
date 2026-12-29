package dev.xdpxi.xdlib.api.v7.dimension.worldgen;

import java.util.ArrayList;
import java.util.List;

/**
 * A conditional block replacement applied to the top layer of terrain, before the default top and
 * filler blocks. Rules run in list order and the first match wins.
 */
public class SurfaceRule {
  public String block = Blocks.STONE;

  /** Lowest world y where the rule applies, or null. */
  public Integer minY;

  /** Highest world y where the rule applies, or null. */
  public Integer maxY;

  /** Restrict to these biomes (ids), or empty for all. */
  public List<String> biomes = new ArrayList<>();

  /** Apply where a noise value lies between {@link #noiseMin} and {@link #noiseMax}. */
  public boolean useNoise = false;

  public double noiseFrequency = 0.05;
  public double noiseMin = 0.3;
  public double noiseMax = 1.0;

  /** True: apply to the surface block only. False: apply to the whole {@code depth} layer. */
  public boolean surfaceOnly = true;

  /** True: apply only underwater (below the sea level). Null: no water condition. */
  public Boolean underwater;

  public static SurfaceRule of(String block) {
    SurfaceRule r = new SurfaceRule();
    r.block = block;
    return r;
  }

  public SurfaceRule y(Integer min, Integer max) {
    minY = min;
    maxY = max;
    return this;
  }

  public SurfaceRule biome(String... ids) {
    for (String s : ids) biomes.add(s);
    return this;
  }

  public SurfaceRule noise(double frequency, double min, double max) {
    useNoise = true;
    noiseFrequency = frequency;
    noiseMin = min;
    noiseMax = max;
    return this;
  }

  public SurfaceRule wholeLayer() {
    surfaceOnly = false;
    return this;
  }

  public SurfaceRule underwater(boolean v) {
    underwater = v;
    return this;
  }
}
