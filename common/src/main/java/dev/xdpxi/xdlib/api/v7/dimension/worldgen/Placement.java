package dev.xdpxi.xdlib.api.v7.dimension.worldgen;

/** Where and how often a feature generates. */
public class Placement {
  public enum Mode {
    /** On the terrain surface (world surface height map). */
    SURFACE,
    /** At a random y inside {@link Placement#minY} to {@link Placement#maxY}. */
    HEIGHT_RANGE
  }

  public enum Distribution {
    UNIFORM,
    /** Peaks in the middle of the y range. */
    TRIANGLE
  }

  public Mode mode = Mode.SURFACE;

  /** Attempts per chunk. */
  public int count = 1;

  /** If set, attempts per chunk are uniform in {@code [count, countMax]}. */
  public Integer countMax;

  /** If above 0, each chunk generates the feature with chance {@code 1/rarity}. */
  public int rarity = 0;

  public int minY = -64;
  public int maxY = 128;
  public Distribution distribution = Distribution.UNIFORM;

  /**
   * If set, the attempt count rises where the biome noise is above this value (datapack backends)
   * or is skipped below it (native backends).
   */
  public Double noiseThreshold;

  public GenerationStep step;

  public static Placement surface(int count) {
    Placement p = new Placement();
    p.count = count;
    return p;
  }

  public static Placement range(int count, int minY, int maxY) {
    Placement p = new Placement();
    p.mode = Mode.HEIGHT_RANGE;
    p.count = count;
    p.minY = minY;
    p.maxY = maxY;
    return p;
  }

  public Placement count(int v) {
    count = v;
    return this;
  }

  public Placement count(int min, int max) {
    count = min;
    countMax = max;
    return this;
  }

  public Placement rarity(int v) {
    rarity = v;
    return this;
  }

  public Placement heights(int min, int max) {
    mode = Mode.HEIGHT_RANGE;
    minY = min;
    maxY = max;
    return this;
  }

  public Placement triangle() {
    distribution = Distribution.TRIANGLE;
    return this;
  }

  public Placement noiseThreshold(double v) {
    noiseThreshold = v;
    return this;
  }

  public Placement step(GenerationStep v) {
    step = v;
    return this;
  }
}
