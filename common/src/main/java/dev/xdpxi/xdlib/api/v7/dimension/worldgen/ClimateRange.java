package dev.xdpxi.xdlib.api.v7.dimension.worldgen;

/** An inclusive range of a climate value, from -1 to 1. The default accepts every value. */
public class ClimateRange {
  public double min = -1.0;
  public double max = 1.0;

  public ClimateRange() {}

  public ClimateRange(double min, double max) {
    this.min = min;
    this.max = max;
  }

  /** Distance of {@code v} outside the range, or 0 inside. */
  public double distance(double v) {
    if (v < min) return min - v;
    if (v > max) return v - max;
    return 0;
  }
}
