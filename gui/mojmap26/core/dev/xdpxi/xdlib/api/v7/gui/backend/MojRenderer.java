package dev.xdpxi.xdlib.api.v7.gui.backend;

import dev.xdpxi.xdlib.api.v7.gui.GuiFeature;
import dev.xdpxi.xdlib.api.v7.gui.GuiId;
import dev.xdpxi.xdlib.api.v7.gui.GuiRenderer;
import dev.xdpxi.xdlib.api.v7.gui.GuiText;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

/** {@link GuiRenderer} over {@code GuiGraphicsExtractor}. Created once per frame callback. */
final class MojRenderer implements GuiRenderer {
  private final MojmapBackend backend;
  private final GuiGraphicsExtractor g;
  private final Font font;
  private int layerDepth;

  MojRenderer(MojmapBackend backend, GuiGraphicsExtractor graphics) {
    this.backend = backend;
    this.g = graphics;
    this.font = Minecraft.getInstance().font;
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
    // Same four strips vanilla draws for an outline. Not every version has renderOutline.
    g.fill(x, y, x + width, y + 1, argb);
    g.fill(x, y + height - 1, x + width, y + height, argb);
    g.fill(x, y + 1, x + 1, y + height - 1, argb);
    g.fill(x + width - 1, y + 1, x + width, y + height - 1, argb);
  }

  @Override
  public int text(GuiText text, int x, int y, int argb, boolean shadow) {
    return MojCompat.text(g, font, backend.toComponent(text), x, y, argb, shadow);
  }

  @Override
  public int wrappedText(GuiText text, int x, int y, int maxWidth, int argb, boolean shadow) {
    for (FormattedCharSequence line : font.split(backend.toComponent(text), maxWidth)) {
      MojCompat.line(g, font, line, x, y, argb, shadow);
      y += font.lineHeight;
    }
    return y;
  }

  @Override
  public int textWidth(GuiText text) {
    return font.width(backend.toComponent(text));
  }

  @Override
  public int lineHeight() {
    return font.lineHeight;
  }

  @Override
  public int wrappedLineCount(GuiText text, int maxWidth) {
    return font.split(backend.toComponent(text), maxWidth).size();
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
    MojCompat.texture(
        g, texture, x, y, width, height, u, v, regionWidth, regionHeight, textureWidth, textureHeight, tintArgb);
  }

  @Override
  public void sprite(GuiId sprite, int x, int y, int width, int height) {
    MojCompat.sprite(g, sprite, x, y, width, height);
  }

  @Override
  public void item(String itemId, int x, int y) {
    MojCompat.item(g, MojCompat.stack(itemId), x, y);
  }

  @Override
  public void itemStack(Object nativeStack, int x, int y) {
    MojCompat.item(g, (ItemStack) nativeStack, x, y);
  }

  @Override
  public void itemDecorations(Object nativeStack, int x, int y) {
    MojCompat.itemDecorations(g, font, (ItemStack) nativeStack, x, y);
  }

  @Override
  public void playerPreview(int x, int y, int size, float lookX, float lookY) {
    MojCompat.playerPreview(g, x, y, size, lookX, lookY);
  }

  @Override
  public void tooltip(List<GuiText> lines, int mouseX, int mouseY) {
    List<Component> list = new ArrayList<>(lines.size());
    for (GuiText t : lines) {
      list.add(backend.toComponent(t));
    }
    MojCompat.tooltip(g, font, list, mouseX, mouseY);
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
    MojCompat.push(g);
  }

  @Override
  public void pop() {
    MojCompat.pop(g);
  }

  @Override
  public void translate(float x, float y) {
    MojCompat.translate(g, x, y);
  }

  @Override
  public void scale(float x, float y) {
    MojCompat.scale(g, x, y);
  }

  @Override
  public void rotate(float radians) {
    MojCompat.rotate(g, radians);
  }

  @Override
  public void beginLayer() {
    MojCompat.beginLayer(g);
    layerDepth++;
  }

  @Override
  public void endLayer() {
    if (layerDepth > 0) {
      layerDepth--;
      MojCompat.endLayer(g);
    }
  }

  @Override
  public int guiWidth() {
    return g.guiWidth();
  }

  @Override
  public int guiHeight() {
    return g.guiHeight();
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
