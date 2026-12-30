package dev.xdpxi.xdlib.api.v7.message;

import dev.xdpxi.xdlib.api.v7.gui.GuiRenderer;

/** Replaces how a line or the background of a message is positioned. Client side only. */
public interface MessagePose {
  /**
   * Applies the transformation. The renderer is between {@code push} and {@code pop}.
   *
   * @param frame animated values and measured size for this frame
   */
  void apply(Message message, GuiRenderer renderer, Frame frame);

  /** Animated values of one frame. */
  final class Frame {
    public final float x;
    public final float y;
    public final float size;
    public final float rotationX;
    public final float rotationY;
    public final float rotationZ;

    /** Unscaled width of the line or block that is drawn. */
    public final float width;

    /** Unscaled height of the text block. */
    public final float height;

    Frame(
        float x,
        float y,
        float size,
        float rotationX,
        float rotationY,
        float rotationZ,
        float width,
        float height) {
      this.x = x;
      this.y = y;
      this.size = size;
      this.rotationX = rotationX;
      this.rotationY = rotationY;
      this.rotationZ = rotationZ;
      this.width = width;
      this.height = height;
    }
  }
}
