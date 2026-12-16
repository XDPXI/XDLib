package dev.xdpxi.xdlib.api.v7.dimension.worldgen;

/**
 * One point of a terrain profile curve. {@code input} is the combined noise value (about -1 to 1)
 * and {@code height} is the height offset in blocks (before amplitude scaling). Points
 * interpolate linearly. Use a profile to make plains, plateaus and cliffs from smooth noise.
 */
public class ProfilePoint {
  public double input;
  public double height;

  public ProfilePoint() {}

  public ProfilePoint(double input, double height) {
    this.input = input;
    this.height = height;
  }
}
