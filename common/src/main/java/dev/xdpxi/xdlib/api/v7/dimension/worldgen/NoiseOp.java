package dev.xdpxi.xdlib.api.v7.dimension.worldgen;

/** How a {@link NoiseLayer} combines with the layers before it. */
public enum NoiseOp {
  ADD,
  SUBTRACT,
  MULTIPLY,
  MAX,
  MIN
}
