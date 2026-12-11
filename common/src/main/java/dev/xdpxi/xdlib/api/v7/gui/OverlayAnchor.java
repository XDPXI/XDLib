package dev.xdpxi.xdlib.api.v7.gui;

/** Point of the screen an overlay is attached to. */
public enum OverlayAnchor {
  TOP_LEFT(0, 0),
  TOP_CENTER(1, 0),
  TOP_RIGHT(2, 0),
  CENTER_LEFT(0, 1),
  CENTER(1, 1),
  CENTER_RIGHT(2, 1),
  BOTTOM_LEFT(0, 2),
  BOTTOM_CENTER(1, 2),
  BOTTOM_RIGHT(2, 2);

  private final int col;
  private final int row;

  OverlayAnchor(int col, int row) {
    this.col = col;
    this.row = row;
  }

  /** X where an element of width {@code w} starts on a screen of width {@code screenW}. */
  public int x(int screenW, int w) {
    return col == 0 ? 0 : col == 1 ? (screenW - w) / 2 : screenW - w;
  }

  /** Y where an element of height {@code h} starts on a screen of height {@code screenH}. */
  public int y(int screenH, int h) {
    return row == 0 ? 0 : row == 1 ? (screenH - h) / 2 : screenH - h;
  }
}
