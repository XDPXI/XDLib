package dev.xdpxi.xdlib.api.v7.dimension.gen;

import java.util.Random;

/** 3D simplex noise (Gustavson). */
public final class SimplexNoise implements NoiseFunction {
  private static final int[][] GRAD3 = {
    {1, 1, 0}, {-1, 1, 0}, {1, -1, 0}, {-1, -1, 0},
    {1, 0, 1}, {-1, 0, 1}, {1, 0, -1}, {-1, 0, -1},
    {0, 1, 1}, {0, -1, 1}, {0, 1, -1}, {0, -1, -1}
  };
  private static final double F3 = 1.0 / 3.0;
  private static final double G3 = 1.0 / 6.0;
  private final int[] perm = new int[512];
  private final int[] permMod12 = new int[512];
  private final double ox, oy, oz;

  public SimplexNoise(long seed) {
    Random r = new Random(seed);
    int[] p = new int[256];
    for (int i = 0; i < 256; i++) p[i] = i;
    for (int i = 255; i > 0; i--) {
      int j = r.nextInt(i + 1);
      int t = p[i];
      p[i] = p[j];
      p[j] = t;
    }
    for (int i = 0; i < 512; i++) {
      perm[i] = p[i & 255];
      permMod12[i] = perm[i] % 12;
    }
    ox = r.nextDouble() * 256;
    oy = r.nextDouble() * 256;
    oz = r.nextDouble() * 256;
  }

  private static double dot(int[] g, double x, double y, double z) {
    return g[0] * x + g[1] * y + g[2] * z;
  }

  @Override
  public double sample(double xin, double yin, double zin) {
    xin += ox;
    yin += oy;
    zin += oz;
    double s = (xin + yin + zin) * F3;
    int i = (int) Math.floor(xin + s);
    int j = (int) Math.floor(yin + s);
    int k = (int) Math.floor(zin + s);
    double t = (i + j + k) * G3;
    double x0 = xin - (i - t), y0 = yin - (j - t), z0 = zin - (k - t);
    int i1, j1, k1, i2, j2, k2;
    if (x0 >= y0) {
      if (y0 >= z0) {
        i1 = 1;
        j1 = 0;
        k1 = 0;
        i2 = 1;
        j2 = 1;
        k2 = 0;
      } else if (x0 >= z0) {
        i1 = 1;
        j1 = 0;
        k1 = 0;
        i2 = 1;
        j2 = 0;
        k2 = 1;
      } else {
        i1 = 0;
        j1 = 0;
        k1 = 1;
        i2 = 1;
        j2 = 0;
        k2 = 1;
      }
    } else {
      if (y0 < z0) {
        i1 = 0;
        j1 = 0;
        k1 = 1;
        i2 = 0;
        j2 = 1;
        k2 = 1;
      } else if (x0 < z0) {
        i1 = 0;
        j1 = 1;
        k1 = 0;
        i2 = 0;
        j2 = 1;
        k2 = 1;
      } else {
        i1 = 0;
        j1 = 1;
        k1 = 0;
        i2 = 1;
        j2 = 1;
        k2 = 0;
      }
    }
    double x1 = x0 - i1 + G3, y1 = y0 - j1 + G3, z1 = z0 - k1 + G3;
    double x2 = x0 - i2 + 2 * G3, y2 = y0 - j2 + 2 * G3, z2 = z0 - k2 + 2 * G3;
    double x3 = x0 - 1 + 3 * G3, y3 = y0 - 1 + 3 * G3, z3 = z0 - 1 + 3 * G3;
    int ii = i & 255, jj = j & 255, kk = k & 255;
    double n0 = corner(ii, jj, kk, x0, y0, z0);
    double n1 = corner(ii + i1, jj + j1, kk + k1, x1, y1, z1);
    double n2 = corner(ii + i2, jj + j2, kk + k2, x2, y2, z2);
    double n3 = corner(ii + 1, jj + 1, kk + 1, x3, y3, z3);
    double r = 32.0 * (n0 + n1 + n2 + n3);
    return r < -1 ? -1 : (r > 1 ? 1 : r);
  }

  private double corner(int i, int j, int k, double x, double y, double z) {
    double t = 0.6 - x * x - y * y - z * z;
    if (t < 0) return 0;
    int gi = permMod12[(i & 255) + perm[(j & 255) + perm[k & 255]]];
    t *= t;
    return t * t * dot(GRAD3[gi], x, y, z);
  }
}
