package dev.xdpxi.xdlib.api.v7.dimension.worldgen;

/** Noise based caves. The terrain is carved where the cave noise is above the threshold. */
public class CaveConfig {
  public boolean enabled = true;

  /** Cave noise frequency in cycles per block. */
  public double frequency = 0.02;

  /**
   * Noise value above which stone is removed. Higher values make fewer, smaller caves. 0.3 removes
   * about 8 percent of the cave height range, 0.45 about 1 percent.
   */
  public double threshold = 0.3;

  /** Vertical stretch. Values below 1 make tall caves. Values above 1 make flat caves. */
  public double verticalScale = 1.5;

  /** Lowest y that can have caves. */
  public int minY = -56;

  /** Highest y that can have caves. Keep below the surface to avoid open pits. */
  public int maxY = 56;

  /** Stops caves from breaking through the bedrock layer. */
  public boolean protectBedrock = true;

  public CaveConfig enabled(boolean v) {
    enabled = v;
    return this;
  }

  public CaveConfig frequency(double v) {
    frequency = v;
    return this;
  }

  public CaveConfig threshold(double v) {
    threshold = v;
    return this;
  }

  public CaveConfig verticalScale(double v) {
    verticalScale = v;
    return this;
  }

  public CaveConfig range(int minY, int maxY) {
    this.minY = minY;
    this.maxY = maxY;
    return this;
  }
}
