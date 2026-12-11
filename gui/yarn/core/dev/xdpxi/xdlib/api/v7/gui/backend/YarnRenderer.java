package dev.xdpxi.xdlib.api.v7.gui.backend;

import dev.xdpxi.xdlib.api.v7.gui.GuiId;
import dev.xdpxi.xdlib.api.v7.gui.GuiRenderer;
import dev.xdpxi.xdlib.api.v7.gui.GuiText;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;

/** {@link GuiRenderer} over {@code DrawContext}. Created once per frame callback. */
final class YarnRenderer implements GuiRenderer {
  private final YarnBackend backend;
  private final DrawContext g;
  private final TextRenderer font;
  private int layerDepth;

  YarnRenderer(YarnBackend backend, DrawContext context) {
    this.backend = backend;
    this.g = context;
    this.font = MinecraftClient.getInstance().textRenderer;
  }

  @Override
  public void fill(int x1, int y1, int x2, int y2, int argb) {
    g.fill(x1, y1, x2, y2, argb);
  }

  @Override
  public void gradient(int x1, int y1, int x2, int y2, int topArgb, int bottomArgb) {
    g.fillGradient(x1, y1, x2, y2, topArgb, bottomArgb);
  }

  @Override
  public void border(int x, int y, int width, int height, int argb) {
    // Same four strips vanilla draws for an outline. Not every version has drawBorder.
    g.fill(x, y, x + width, y + 1, argb);
    g.fill(x, y + height - 1, x + width, y + height, argb);
    g.fill(x, y + 1, x + 1, y + height - 1, argb);
    g.fill(x + width - 1, y + 1, x + width, y + height - 1, argb);
  }

  @Override
  public int text(GuiText text, int x, int y, int argb, boolean shadow) {
    return YarnCompat.text(g, font, backend.toText(text), x, y, argb, shadow);
  }

  @Override
  public int wrappedText(GuiText text, int x, int y, int maxWidth, int argb, boolean shadow) {
    for (OrderedText line : font.wrapLines(backend.toText(text), maxWidth)) {
      YarnCompat.line(g, font, line, x, y, argb, shadow);
      y += font.fontHeight;
    }
    return y;
  }

  @Override
  public int textWidth(GuiText text) {
    return font.getWidth(backend.toText(text));
  }

  @Override
  public int lineHeight() {
    return font.fontHeight;
  }

  @Override
  public int wrappedLineCount(GuiText text, int maxWidth) {
    return font.wrapLines(backend.toText(text), maxWidth).size();
  }

  @Override
  public void texture(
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
      int tintArgb) {
    YarnCompat.texture(
        g, texture, x, y, width, height, u, v, regionWidth, regionHeight, textureWidth, textureHeight, tintArgb);
  }

  @Override
  public void sprite(GuiId sprite, int x, int y, int width, int height) {
    YarnCompat.sprite(g, sprite, x, y, width, height);
  }

  @Override
  public void item(String itemId, int x, int y) {
    YarnCompat.item(g, YarnCompat.stack(itemId), x, y);
  }

  @Override
  public void itemStack(Object nativeStack, int x, int y) {
    YarnCompat.item(g, (ItemStack) nativeStack, x, y);
  }

  @Override
  public void itemDecorations(Object nativeStack, int x, int y) {
    YarnCompat.itemDecorations(g, font, (ItemStack) nativeStack, x, y);
  }

  @Override
  public void playerPreview(int x, int y, int size, float lookX, float lookY) {
    YarnCompat.playerPreview(g, x, y, size, lookX, lookY);
  }

  @Override
  public void tooltip(List<GuiText> lines, int mouseX, int mouseY) {
    List<Text> list = new ArrayList<>(lines.size());
    for (GuiText t : lines) {
      list.add(backend.toText(t));
    }
    YarnCompat.tooltip(g, font, list, mouseX, mouseY);
  }

  @Override
  public void pushClip(int x, int y, int width, int height) {
    g.enableScissor(x, y, x + width, y + height);
  }

  @Override
  public void popClip() {
    g.disableScissor();
  }

  @Override
  public void push() {
    YarnCompat.push(g);
  }

  @Override
  public void pop() {
    YarnCompat.pop(g);
  }

  @Override
  public void translate(float x, float y) {
    YarnCompat.translate(g, x, y);
  }

  @Override
  public void scale(float x, float y) {
    YarnCompat.scale(g, x, y);
  }

  @Override
  public void rotate(float radians) {
    YarnCompat.rotate(g, radians);
  }

  @Override
  public void beginLayer() {
    YarnCompat.beginLayer(g);
    layerDepth++;
  }

  @Override
  public void endLayer() {
    if (layerDepth > 0) {
      layerDepth--;
      YarnCompat.endLayer(g);
    }
  }

  @Override
  public int guiWidth() {
    return g.getScaledWindowWidth();
  }

  @Override
  public int guiHeight() {
    return g.getScaledWindowHeight();
  }

  @Override
  public String backendName() {
    return backend.name();
  }

  @Override
  public Object nativeContext() {
    return g;
  }

  @Override
  public Object nativeFont() {
    return font;
  }
}
