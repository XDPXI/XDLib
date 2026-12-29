package dev.xdpxi.xdlib.api.v7.dimension.worldgen;

/** One noise octave stack. Layers combine in order using {@link #op}. */
public class NoiseLayer {
  public NoiseType type = NoiseType.PERLIN;

  /** Base frequency in cycles per block. {@code 0.01} gives features about 100 blocks wide. */
  public double frequency = 0.01;

  /** Weight of this layer. Combined values are scaled by the {@link NoiseConfig} amplitude. */
  public double amplitude = 1.0;

  /** Number of stacked octaves, 1 to 16. */
  public int octaves = 4;

  /** Amplitude multiplier per octave. */
  public double persistence = 0.5;

  /** Frequency multiplier per octave. Datapack backends always use 2. */
  public double lacunarity = 2.0;

  public double offsetX = 0;
  public double offsetZ = 0;

  /** Added to the dimension seed, so layers differ. */
  public int seedOffset = 0;

  /** Vertical frequency scale. 0 gives a 2D height noise, above 0 gives 3D noise. */
  public double yScale = 0;

  /** Lower clamp for the layer output, or null. Output range is about -1 to 1. */
  public Double min;

  /** Upper clamp for the layer output, or null. */
  public Double max;

  public NoiseOp op = NoiseOp.ADD;

  public NoiseLayer type(NoiseType v) {
    type = v;
    return this;
  }

  public NoiseLayer frequency(double v) {
    frequency = v;
    return this;
  }

  public NoiseLayer amplitude(double v) {
    amplitude = v;
    return this;
  }

  public NoiseLayer octaves(int v) {
    octaves = v;
    return this;
  }

  public NoiseLayer persistence(double v) {
    persistence = v;
    return this;
  }

  public NoiseLayer lacunarity(double v) {
    lacunarity = v;
    return this;
  }

  public NoiseLayer offset(double x, double z) {
    offsetX = x;
    offsetZ = z;
    return this;
  }

  public NoiseLayer seedOffset(int v) {
    seedOffset = v;
    return this;
  }

  public NoiseLayer yScale(double v) {
    yScale = v;
    return this;
  }

  /** Clamps the layer output to {@code [min, max]}. Use this to build thresholds and plateaus. */
  public NoiseLayer clamp(double min, double max) {
    this.min = min;
    this.max = max;
    return this;
  }

  public NoiseLayer op(NoiseOp v) {
    op = v;
    return this;
  }

  public static NoiseLayer of(NoiseType type, double frequency, double amplitude) {
    return new NoiseLayer().type(type).frequency(frequency).amplitude(amplitude);
  }
}
