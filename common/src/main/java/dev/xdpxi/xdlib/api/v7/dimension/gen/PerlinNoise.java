package dev.xdpxi.xdlib.api.v7.dimension.gen;

import java.util.Random;

/** Improved Perlin noise (Ken Perlin, 2002) with a seeded permutation table. */
public final class PerlinNoise implements NoiseFunction {
  private final int[] p = new int[512];
  private final double ox, oy, oz;

  public PerlinNoise(long seed) {
    Random r = new Random(seed);
    int[] perm = new int[256];
    for (int i = 0; i < 256; i++) perm[i] = i;
    for (int i = 255; i > 0; i--) {
      int j = r.nextInt(i + 1);
      int t = perm[i];
      perm[i] = perm[j];
      perm[j] = t;
    }
    for (int i = 0; i < 512; i++) p[i] = perm[i & 255];
    ox = r.nextDouble() * 256;
    oy = r.nextDouble() * 256;
    oz = r.nextDouble() * 256;
  }

  private static double fade(double t) {
    return t * t * t * (t * (t * 6 - 15) + 10);
  }

  private static double lerp(double t, double a, double b) {
    return a + t * (b - a);
  }

  private static double grad(int hash, double x, double y, double z) {
    int h = hash & 15;
    double u = h < 8 ? x : y;
    double v = h < 4 ? y : (h == 12 || h == 14 ? x : z);
    return ((h & 1) == 0 ? u : -u) + ((h & 2) == 0 ? v : -v);
  }

  @Override
  public double sample(double x, double y, double z) {
    x += ox;
    y += oy;
    z += oz;
    int xi = (int) Math.floor(x);
    int yi = (int) Math.floor(y);
    int zi = (int) Math.floor(z);
    double xf = x - xi, yf = y - yi, zf = z - zi;
    xi &= 255;
    yi &= 255;
    zi &= 255;
    double u = fade(xf), v = fade(yf), w = fade(zf);
    int a = p[xi] + yi, aa = p[a] + zi, ab = p[a + 1] + zi;
    int b = p[xi + 1] + yi, ba = p[b] + zi, bb = p[b + 1] + zi;
    double r =
        lerp(
            w,
            lerp(
                v,
                lerp(u, grad(p[aa], xf, yf, zf), grad(p[ba], xf - 1, yf, zf)),
                lerp(u, grad(p[ab], xf, yf - 1, zf), grad(p[bb], xf - 1, yf - 1, zf))),
            lerp(
                v,
                lerp(
                    u,
                    grad(p[aa + 1], xf, yf, zf - 1),
                    grad(p[ba + 1], xf - 1, yf, zf - 1)),
                lerp(
                    u,
                    grad(p[ab + 1], xf, yf - 1, zf - 1),
                    grad(p[bb + 1], xf - 1, yf - 1, zf - 1))));
    // Raw range is about [-1, 1] with low variance. Stretch a little to use the range.
    double s = r * 1.15;
    return s < -1 ? -1 : (s > 1 ? 1 : s);
  }
}
