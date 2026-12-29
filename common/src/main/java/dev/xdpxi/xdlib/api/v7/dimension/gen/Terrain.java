package dev.xdpxi.xdlib.api.v7.dimension.gen;

import dev.xdpxi.xdlib.api.v7.dimension.Dimension;
import dev.xdpxi.xdlib.api.v7.dimension.worldgen.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Builds the terrain density function of a dimension from its {@link NoiseConfig}, {@link
 * CaveConfig} and height range. Both the native sampler and the datapack writer use it.
 */
public final class Terrain {
  /** Terrain without caves. */
  public final Density base;

  /** Terrain with caves. Equal to {@link #base} when caves are off. */
  public final Density carved;

  /** Every noise layer used by the trees, in a stable order. */
  public final List<NoiseLayer> layers = new ArrayList<>();

  /** The cave layer, or null. */
  public final NoiseLayer caveLayer;

  public final int minY;
  public final int maxY;
  public final double smoothing;

  /** True when the terrain depends on x and z only below the cave range, so a height map works. */
  public final boolean heightmap;

  private Terrain(Dimension d) {
    WorldGen g = d.worldGen;
    NoiseConfig n = g.noise;
    minY = d.type.minY;
    maxY = d.type.minY + d.type.height;
    smoothing = n.smoothing;
    for (NoiseLayer l : n.layers) layers.add(l);

    Density field = null;
    boolean flat = true;
    for (NoiseLayer l : n.layers) {
      Density term = Density.noise(l).times(l.amplitude);
      if (l.yScale != 0) flat = false;
      if (field == null) {
        field = term;
        continue;
      }
      switch (l.op) {
        case SUBTRACT:
          field = field.plus(term.times(-1));
          break;
        case MULTIPLY:
          field = field.times(term);
          break;
        case MAX:
          field = field.max(term);
          break;
        case MIN:
          field = field.min(term);
          break;
        default:
          field = field.plus(term);
      }
    }
    heightmap = flat && n.shape == TerrainShape.SURFACE;
    Density shaped = field;
    if (!n.profile.isEmpty()) {
      double[] loc = new double[n.profile.size()];
      double[] val = new double[n.profile.size()];
      for (int i = 0; i < loc.length; i++) {
        loc[i] = n.profile.get(i).input;
        val[i] = n.profile.get(i).height;
      }
      shaped = field.spline(loc, val);
    }
    Density height = shaped.times(n.amplitude);
    double s = n.smoothing;
    Density density;
    switch (n.shape) {
      case CAVERN:
        {
          double floorTop = minY + n.floorHeight;
          double ceilBottom = maxY - n.ceilingDepth;
          Density floor =
              Density.gradient(minY, maxY, (floorTop - minY) / s, (floorTop - maxY) / s);
          Density ceil =
              Density.gradient(minY, maxY, (minY - ceilBottom) / s, (maxY - ceilBottom) / s);
          density = floor.max(ceil).plus(height.times(1.0 / s));
          break;
        }
      case ISLANDS:
        {
          double c = n.islandCenterY;
          Density dist =
              Density.gradient(minY, maxY, (minY - c) / s, (maxY - c) / s).abs().times(-1);
          Density lens = shaped.plus(-n.islandThreshold).times(2 * n.islandThickness / s);
          density = lens.plus(dist);
          break;
        }
      default:
        {
          Density grad =
              Density.gradient(minY, maxY, (n.baseHeight - minY) / s, (n.baseHeight - maxY) / s);
          Density h = height;
          if (n.minHeight != null || n.maxHeight != null) {
            double lo = n.minHeight == null ? -100000 : n.minHeight - n.baseHeight;
            double hi = n.maxHeight == null ? 100000 : n.maxHeight - n.baseHeight;
            h = height.clamp(lo, hi);
          }
          density = grad.plus(h.times(1.0 / s));
        }
    }
    base = density;
    CaveConfig c = g.caves;
    if (c.enabled) {
      NoiseLayer cl = new NoiseLayer();
      cl.type = NoiseType.PERLIN;
      cl.frequency = c.frequency;
      cl.octaves = 3;
      cl.persistence = 0.5;
      cl.yScale = 1.0 / c.verticalScale;
      cl.seedOffset = 9001;
      caveLayer = cl;
      layers.add(cl);
      int lo = c.minY;
      if (c.protectBedrock) lo = Math.max(lo, minY + g.surface.bedrockThickness + 1);
      int hi = Math.min(c.maxY, maxY - 2);
      Density mask = Density.gradient(lo - 4, lo, -3, 0).plus(Density.gradient(hi, hi + 4, 0, -3));
      Density input = Density.noise(cl).plus(mask);
      carved = input.rangeChoice(c.threshold, 1000, Density.constant(-1), base);
    } else {
      caveLayer = null;
      carved = base;
    }
  }

  public static Terrain of(Dimension d) {
    return new Terrain(d);
  }

  /** The final density function: positive means solid. */
  public Density finalDensity() {
    return carved.interpolated();
  }
}
