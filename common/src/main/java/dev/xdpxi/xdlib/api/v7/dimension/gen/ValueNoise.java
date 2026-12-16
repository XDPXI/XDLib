package dev.xdpxi.xdlib.api.v7.dimension.gen;

/** Smooth value noise on an integer lattice. */
public final class ValueNoise implements NoiseFunction {
  private final long seed;

  public ValueNoise(long seed) {
    this.seed = seed;
  }

  private double lattice(int x, int y, int z) {
    long h = seed;
    h ^= x * 0x9E3779B97F4A7C15L;
    h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
    h ^= y * 0xC2B2AE3D27D4EB4FL;
    h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
    h ^= z * 0x165667B19E3779F9L;
    h = (h ^ (h >>> 31)) * 0x9E3779B97F4A7C15L;
    h ^= h >>> 29;
    return ((h >>> 11) / (double) (1L << 53)) * 2.0 - 1.0;
  }

  private static double smooth(double t) {
    return t * t * (3 - 2 * t);
  }

  private static double lerp(double t, double a, double b) {
    return a + t * (b - a);
  }

  @Override
  public double sample(double x, double y, double z) {
    int xi = (int) Math.floor(x), yi = (int) Math.floor(y), zi = (int) Math.floor(z);
    double u = smooth(x - xi), v = smooth(y - yi), w = smooth(z - zi);
    return lerp(
        w,
        lerp(
            v,
            lerp(u, lattice(xi, yi, zi), lattice(xi + 1, yi, zi)),
            lerp(u, lattice(xi, yi + 1, zi), lattice(xi + 1, yi + 1, zi))),
        lerp(
            v,
            lerp(u, lattice(xi, yi, zi + 1), lattice(xi + 1, yi, zi + 1)),
            lerp(u, lattice(xi, yi + 1, zi + 1), lattice(xi + 1, yi + 1, zi + 1))));
  }
}
