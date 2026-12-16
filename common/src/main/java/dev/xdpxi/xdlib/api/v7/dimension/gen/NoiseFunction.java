package dev.xdpxi.xdlib.api.v7.dimension.gen;

/** A deterministic 3D noise source. Output is roughly in {@code [-1, 1]}. */
public interface NoiseFunction {
  double sample(double x, double y, double z);
}
