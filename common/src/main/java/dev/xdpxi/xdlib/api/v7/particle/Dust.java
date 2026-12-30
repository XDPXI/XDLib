package dev.xdpxi.xdlib.api.v7.particle;

/** A coloured dust particle. Pass it wherever an effect accepts a particle. */
public final class Dust {
  private final int rgb;
  private final float size;

  private Dust(int rgb, float size) {
    this.rgb = rgb & 0xFFFFFF;
    this.size = size;
  }

  /**
   * @param rgb colour as {@code 0xRRGGBB}
   * @param size particle scale, normally from 0.01 to 4
   */
  public static Dust of(int rgb, float size) {
    return new Dust(rgb, size);
  }

  public static Dust of(int rgb) {
    return new Dust(rgb, 1f);
  }

  public int rgb() {
    return rgb;
  }

  public float size() {
    return size;
  }

  @Override
  public boolean equals(Object o) {
    return o instanceof Dust && ((Dust) o).rgb == rgb && ((Dust) o).size == size;
  }

  @Override
  public int hashCode() {
    return rgb * 31 + Float.floatToIntBits(size);
  }
}
