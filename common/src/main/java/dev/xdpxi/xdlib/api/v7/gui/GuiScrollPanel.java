package dev.xdpxi.xdlib.api.v7.gui;

/**
 * A container that scrolls its children vertically with the mouse wheel and a scroll bar.
 *
 * <p>Drawn children (labels, images, custom components) are clipped with a scissor. Native widgets
 * such as buttons cannot be clipped by Minecraft, so the panel hides a native child whenever it is
 * not completely inside the viewport.
 */
public class GuiScrollPanel extends GuiContainer {
  private static final int BAR_WIDTH = 6;

  private double scroll;
  private int contentHeight = -1;
  private boolean draggingBar;
  private double dragOffset;
  private boolean showBar = true;

  GuiScrollPanel() {}

  /** Current scroll offset in pixels. */
  public double scroll() {
    return scroll;
  }

  public void setScroll(double value) {
    this.scroll = clamp(value);
    sync();
  }

  /** Overrides the content height. Pass -1 to measure from the children. */
  public void setContentHeight(int height) {
    this.contentHeight = height;
    this.scroll = clamp(scroll);
    sync();
  }

  /** Height of the scrolled content. */
  public int contentHeight() {
    if (contentHeight >= 0) {
      return contentHeight;
    }
    int h = 0;
    for (GuiComponent c : children()) {
      h = Math.max(h, c.y() + c.height());
    }
    return h;
  }

  public int maxScroll() {
    return Math.max(0, contentHeight() - height());
  }

  private double clamp(double v) {
    return Math.max(0, Math.min(maxScroll(), v));
  }

  @Override
  protected int childOriginY() {
    return absY() - (int) Math.round(scroll);
  }

  @Override
  protected boolean isChildShown(GuiComponent child) {
    if (child.nativeWidget() == null && !(child instanceof GuiContainer)) {
      return true;
    }
    int top = child.absY();
    int bottom = top + child.height();
    return top >= absY() && bottom <= absY() + height();
  }

  @Override
  protected void render(GuiRenderer r, int mouseX, int mouseY, float partialTick) {
    sync();
    r.pushClip(absX(), absY(), width(), height());
    super.render(r, mouseX, mouseY, partialTick);
    r.popClip();
    if (showBar && maxScroll() > 0) {
      int bx = absX() + width() - BAR_WIDTH;
      r.fill(bx, absY(), bx + BAR_WIDTH, absY() + height(), 0xFF000000);
      int thumbH = thumbHeight();
      int ty = thumbY();
      r.fill(bx, ty, bx + BAR_WIDTH, ty + thumbH, 0xFF808080);
      r.fill(bx, ty, bx + BAR_WIDTH - 1, ty + thumbH - 1, 0xFFC0C0C0);
    }
  }

  private int thumbHeight() {
    return Math.max(32, (int) ((long) height() * height() / Math.max(1, contentHeight())));
  }

  private int thumbY() {
    int track = height() - thumbHeight();
    return absY() + (maxScroll() == 0 ? 0 : (int) (track * (scroll / maxScroll())));
  }

  @Override
  protected boolean mouseClicked(double x, double y, int button) {
    if (!contains(x, y)) {
      return false;
    }
    if (showBar && maxScroll() > 0 && button == 0 && x >= absX() + width() - BAR_WIDTH) {
      draggingBar = true;
      int ty = thumbY();
      if (y >= ty && y < ty + thumbHeight()) {
        dragOffset = y - ty;
      } else {
        dragOffset = thumbHeight() / 2.0;
        dragTo(y);
      }
      return true;
    }
    return super.mouseClicked(x, y, button);
  }

  private void dragTo(double y) {
    int track = Math.max(1, height() - thumbHeight());
    setScroll(((y - dragOffset - absY()) / track) * maxScroll());
  }

  @Override
  protected boolean mouseDragged(double x, double y, int button, double dx, double dy) {
    if (draggingBar) {
      dragTo(y);
      return true;
    }
    return super.mouseDragged(x, y, button, dx, dy);
  }

  @Override
  protected boolean mouseReleased(double x, double y, int button) {
    boolean was = draggingBar;
    draggingBar = false;
    return was || super.mouseReleased(x, y, button);
  }

  @Override
  protected boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
    if (!contains(x, y) || maxScroll() == 0) {
      return false;
    }
    setScroll(scroll - vertical * 12);
    return true;
  }

  /** Builder for scroll panels. */
  public static class Builder extends GuiComponent.Builder<Builder, GuiScrollPanel> {
    Builder(GuiScrollPanel p) {
      super(p);
    }

    @Override
    protected Builder self() {
      return this;
    }

    public Builder add(GuiComponent... children) {
      component.add(children);
      return this;
    }

    public Builder contentHeight(int height) {
      component.contentHeight = height;
      return this;
    }

    public Builder scrollBar(boolean show) {
      component.showBar = show;
      return this;
    }

    public Builder background(int argb) {
      component.setBackground(argb);
      return this;
    }

    public Builder border(int argb) {
      component.setBorder(argb);
      return this;
    }
  }
}
