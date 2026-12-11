package dev.xdpxi.xdlib.api.v7.gui;

/** Draw order group of a HUD overlay. Lower layers draw first. */
public enum OverlayLayer {
  /** Behind everything else you register. */
  BACKGROUND(0),
  /** The normal layer. */
  DEFAULT(100),
  /** Above default overlays. */
  FOREGROUND(200),
  /** Above all other overlays. */
  TOP(300);

  private final int order;

  OverlayLayer(int order) {
    this.order = order;
  }

  public int order() {
    return order;
  }
}
