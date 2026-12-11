package dev.xdpxi.xdlib.api.v7.gui;

/** Information passed to an overlay while it renders. */
public final class OverlayContext {
  private final int screenWidth;
  private final int screenHeight;
  private final float partialTick;
  private final long frame;

  OverlayContext(int screenWidth, int screenHeight, float partialTick, long frame) {
    this.screenWidth = screenWidth;
    this.screenHeight = screenHeight;
    this.partialTick = partialTick;
    this.frame = frame;
  }

  /** GUI width in scaled pixels. */
  public int screenWidth() {
    return screenWidth;
  }

  /** GUI height in scaled pixels. */
  public int screenHeight() {
    return screenHeight;
  }

  /** Fraction of the current tick, for smooth animation. */
  public float partialTick() {
    return partialTick;
  }

  /** Number of HUD frames rendered since start. */
  public long frame() {
    return frame;
  }
}
