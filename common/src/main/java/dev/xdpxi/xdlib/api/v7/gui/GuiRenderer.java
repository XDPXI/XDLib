package dev.xdpxi.xdlib.api.v7.gui;

import java.util.List;

/**
 * Drawing surface for one frame. It wraps the native render context of the running version ({@code
 * GuiGraphics}, {@code DrawContext}, {@code GuiGraphicsExtractor}, or {@code PoseStack} on
 * Minecraft 1.19) and uses Minecraft's own font, textures and render pipelines.
 *
 * <p>Coordinates are GUI pixels (scaled by the GUI scale option), origin top left. Colours are
 * {@code 0xAARRGGBB}. Do not keep a renderer after the callback that received it returns.
 */
public interface GuiRenderer {

  // ---------------------------------------------------------------- shapes

  /** Fills a rectangle from corner (x1,y1) to corner (x2,y2), end exclusive. */
  void fill(int x1, int y1, int x2, int y2, int argb);

  /** Fills a rectangle with a vertical gradient from {@code topArgb} to {@code bottomArgb}. */
  void gradient(int x1, int y1, int x2, int y2, int topArgb, int bottomArgb);

  /** Draws a one pixel rectangle outline inside the given bounds. */
  void border(int x, int y, int width, int height, int argb);

  /** Fills a rectangle and draws a border around it. */
  default void box(int x, int y, int width, int height, int fillArgb, int borderArgb) {
    fill(x, y, x + width, y + height, fillArgb);
    border(x, y, width, height, borderArgb);
  }

  // ---------------------------------------------------------------- text

  /** Draws text with Minecraft's font. Returns the x coordinate after the text. */
  int text(GuiText text, int x, int y, int argb, boolean shadow);

  /** Draws text with shadow in the default vanilla manner. */
  default int text(GuiText text, int x, int y, int argb) {
    return text(text, x, y, argb, true);
  }

  /** Draws a plain string with Minecraft's font. */
  default int text(String text, int x, int y, int argb) {
    return text(GuiText.literal(text), x, y, argb, true);
  }

  /** Draws text centred on {@code centerX}. */
  default void centeredText(GuiText text, int centerX, int y, int argb, boolean shadow) {
    text(text, centerX - textWidth(text) / 2, y, argb, shadow);
  }

  /** Draws text that ends at {@code rightX}. */
  default void rightText(GuiText text, int rightX, int y, int argb, boolean shadow) {
    text(text, rightX - textWidth(text), y, argb, shadow);
  }

  /**
   * Draws text broken into lines no wider than {@code maxWidth}, using the vanilla line splitter.
   *
   * @return the y coordinate below the last line
   */
  int wrappedText(GuiText text, int x, int y, int maxWidth, int argb, boolean shadow);

  /** Width of the text in GUI pixels, measured by Minecraft's font. */
  int textWidth(GuiText text);

  /** Height of one text line (9 in vanilla). */
  int lineHeight();

  /** Number of lines the text needs for {@code maxWidth}. */
  int wrappedLineCount(GuiText text, int maxWidth);

  // ---------------------------------------------------------------- images

  /**
   * Draws part of a texture, stretched to {@code width} x {@code height}.
   *
   * @param texture texture id, for example {@code minecraft:textures/gui/icons.png}
   * @param u,v top left of the region in the texture, in texels
   * @param regionWidth,regionHeight size of the region in texels
   * @param textureWidth,textureHeight full texture size in texels
   */
  void texture(
      GuiId texture,
      int x,
      int y,
      int width,
      int height,
      float u,
      float v,
      int regionWidth,
      int regionHeight,
      int textureWidth,
      int textureHeight,
      int tintArgb);

  /** Draws a whole texture of the given size at 1:1 or stretched. */
  default void texture(
      GuiId texture, int x, int y, int width, int height, int textureWidth, int textureHeight) {
    texture(
        texture,
        x,
        y,
        width,
        height,
        0,
        0,
        textureWidth,
        textureHeight,
        textureWidth,
        textureHeight,
        GuiColor.WHITE);
  }

  /**
   * Draws a sprite from the GUI atlas, for example {@code minecraft:widget/button}. On versions
   * without the atlas ({@link GuiFeature#SPRITE_ATLAS}) the renderer loads {@code
   * textures/gui/sprites/<path>.png} instead and maps the vanilla button sprites to their texture
   * region, so the same call works everywhere.
   */
  void sprite(GuiId sprite, int x, int y, int width, int height);

  // ---------------------------------------------------------------- items

  /** Draws an item icon. {@code itemId} is a registry id such as {@code minecraft:diamond}. */
  void item(String itemId, int x, int y);

  /** Draws a block as its item icon. Same as {@link #item}, blocks are items in the GUI. */
  default void block(String blockId, int x, int y) {
    item(blockId, x, y);
  }

  /** Draws a native item stack object ({@code ItemStack}). */
  void itemStack(Object nativeStack, int x, int y);

  /** Draws the item count and durability decorations for a native item stack. */
  void itemDecorations(Object nativeStack, int x, int y);

  // ---------------------------------------------------------------- entities

  /**
   * Draws the local player like the inventory screen does: the model turns toward the point (lookX,
   * lookY).
   *
   * @param x,y centre of the feet
   * @param size scale, 30 is the inventory size
   * @throws UnsupportedOperationException when {@link GuiFeature#PLAYER_PREVIEW} is absent
   */
  void playerPreview(int x, int y, int size, float lookX, float lookY);

  // ---------------------------------------------------------------- tooltips

  /** Draws a vanilla tooltip box at the mouse position. */
  void tooltip(List<GuiText> lines, int mouseX, int mouseY);

  // ---------------------------------------------------------------- state

  /** Starts clipping to the rectangle. Calls nest, the clip is the intersection. */
  void pushClip(int x, int y, int width, int height);

  /** Ends the most recent clip. */
  void popClip();

  /** Saves the transformation. */
  void push();

  /** Restores the transformation saved by {@link #push}. */
  void pop();

  void translate(float x, float y);

  void scale(float x, float y);

  /** Rotates around the origin, in radians. */
  void rotate(float radians);

  /**
   * Starts a new layer. Everything drawn until {@link #endLayer} appears above what was drawn
   * before, like a tooltip above a window.
   */
  void beginLayer();

  void endLayer();

  /** Width of the GUI in scaled pixels. */
  int guiWidth();

  /** Height of the GUI in scaled pixels. */
  int guiHeight();

  /** Name of the backend, for example {@code mojmap-1.21.1}. */
  String backendName();

  // ---------------------------------------------------------------- native access

  /**
   * The native render context: {@code GuiGraphics} (Mojang names 1.20-1.21.x), {@code
   * GuiGraphicsExtractor} (26.x), {@code DrawContext} (Yarn 1.20+) or {@code PoseStack}/{@code
   * MatrixStack} (1.19). Cast it to the class of your target version.
   */
  Object nativeContext();

  /** The native font ({@code Font} or {@code TextRenderer}). */
  Object nativeFont();

  /** Typed convenience for {@link #nativeContext}. */
  @SuppressWarnings("unchecked")
  default <T> T context() {
    return (T) nativeContext();
  }

  /** Typed convenience for {@link #nativeFont}. */
  @SuppressWarnings("unchecked")
  default <T> T font() {
    return (T) nativeFont();
  }
}
