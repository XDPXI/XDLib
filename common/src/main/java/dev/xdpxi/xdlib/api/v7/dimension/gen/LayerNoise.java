package dev.xdpxi.xdlib.api.v7.dimension.gen;

import dev.xdpxi.xdlib.api.v7.dimension.worldgen.NoiseLayer;
import dev.xdpxi.xdlib.api.v7.dimension.worldgen.NoiseType;

/**
 * A sampler for one {@link NoiseLayer}: fractal octaves of a base noise, normalized to about
 * {@code [-1, 1]}. {@code scale} stretches the horizontal frequency (a larger scale is wider).
 */
public final class LayerNoise {
  private final NoiseFunction[] octaves;
  private final double[] amps;
  private final double[] freqs;
  private final double norm;
  private final NoiseType type;
  private final double yScale;
  private final double ox, oz;
  private final Double min, max;

  public LayerNoise(NoiseLayer l, double scale, long worldSeed) {
    this.type = l.type;
    this.yScale = l.yScale;
    this.ox = l.offsetX;
    this.oz = l.offsetZ;
    this.min = l.min;
    this.max = l.max;
    int n = Math.max(1, Math.min(16, l.octaves));
    octaves = new NoiseFunction[n];
    amps = new double[n];
    freqs = new double[n];
    double a = 1, f = l.frequency / scale, sum = 0;
    for (int i = 0; i < n; i++) {
      long s = worldSeed * 31L + l.seedOffset * 1_000_003L + i * 7_919L;
      octaves[i] = base(type, s);
      amps[i] = a;
      freqs[i] = f;
      sum += a;
      a *= l.persistence;
      f *= l.lacunarity;
    }
    norm = sum;
  }

  private static NoiseFunction base(NoiseType t, long seed) {
    switch (t) {
      case SIMPLEX:
        return new SimplexNoise(seed);
      case VALUE:
        return new ValueNoise(seed);
      default:
        return new PerlinNoise(seed);
    }
  }

  /** Samples the layer, clamped to the layer min and max. Layer amplitude is not applied. */
  public double sample(double x, double y, double z) {
    double xx = x + ox, zz = z + oz;
    double v = 0;
    for (int i = 0; i < octaves.length; i++) {
      double f = freqs[i];
      double s = octaves[i].sample(xx * f, y * f * yScale, zz * f);
      v += s * amps[i];
    }
    v /= norm;
    if (type == NoiseType.RIDGED) v = 1 - 2 * Math.abs(v);
    else if (type == NoiseType.BILLOW) v = 2 * Math.abs(v) - 1;
    if (min != null && v < min) v = min;
    if (max != null && v > max) v = max;
    return v;
  }
}
