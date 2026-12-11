package dev.xdpxi.xdlib.api.v7.gui.backend;

import dev.xdpxi.xdlib.api.v7.gui.GuiId;
import dev.xdpxi.xdlib.api.v7.gui.GuiRenderer;
import dev.xdpxi.xdlib.api.v7.gui.GuiText;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawableHelper;
import net.minecraft.client.util.Window;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;

/**
 * {@link GuiRenderer} over a {@code MatrixStack} (Minecraft 1.19). The native context is the matrix
 * stack. Drawing uses {@code DrawableHelper} and {@code TextRenderer}.
 */
final class YarnRenderer implements GuiRenderer {
  private final YarnBackend backend;
  private final MatrixStack ms;
  private final TextRenderer font;
  private final Deque<int[]> clips = new ArrayDeque<>();
  private int layerDepth;

  YarnRenderer(YarnBackend backend, MatrixStack matrices) {
    this.backend = backend;
    this.ms = matrices;
    this.font = MinecraftClient.getInstance().textRenderer;
  }

  @Override
  public void fill(int x1, int y1, int x2, int y2, int argb) {
    DrawableHelper.fill(ms, x1, y1, x2, y2, argb);
  }

  @Override
  public void gradient(int x1, int y1, int x2, int y2, int topArgb, int bottomArgb) {
    // One strip per pixel row. Simple and exact, and it avoids a protected vanilla method.
    int rows = y2 - y1;
    if (rows <= 0) {
      return;
    }
    for (int i = 0; i < rows; i++) {
      float t = rows == 1 ? 0f : i / (float) (rows - 1);
      int a = lerp(topArgb >>> 24, bottomArgb >>> 24, t);
      int r = lerp((topArgb >> 16) & 0xFF, (bottomArgb >> 16) & 0xFF, t);
      int g = lerp((topArgb >> 8) & 0xFF, (bottomArgb >> 8) & 0xFF, t);
      int b = lerp(topArgb & 0xFF, bottomArgb & 0xFF, t);
      DrawableHelper.fill(ms, x1, y1 + i, x2, y1 + i + 1, a << 24 | r << 16 | g << 8 | b);
    }
  }

  private static int lerp(int a, int b, float t) {
    return Math.round(a + (b - a) * t);
  }

  @Override
  public void border(int x, int y, int width, int height, int argb) {
    fill(x, y, x + width, y + 1, argb);
    fill(x, y + height - 1, x + width, y + height, argb);
    fill(x, y + 1, x + 1, y + height - 1, argb);
    fill(x + width - 1, y + 1, x + width, y + height - 1, argb);
  }

  @Override
  public int text(GuiText text, int x, int y, int argb, boolean shadow) {
    Text t = backend.toText(text);
    return shadow ? font.drawWithShadow(ms, t, x, y, argb) : font.draw(ms, t, x, y, argb);
  }

  @Override
  public int wrappedText(GuiText text, int x, int y, int maxWidth, int argb, boolean shadow) {
    for (OrderedText line : font.wrapLines(backend.toText(text), maxWidth)) {
      if (shadow) {
        font.drawWithShadow(ms, line, x, y, argb);
      } else {
        font.draw(ms, line, x, y, argb);
      }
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
        ms, texture, x, y, width, height, u, v, regionWidth, regionHeight, textureWidth, textureHeight, tintArgb);
  }

  @Override
  public void sprite(GuiId sprite, int x, int y, int width, int height) {
    YarnCompat.sprite(ms, sprite, x, y, width, height);
  }

  @Override
  public void item(String itemId, int x, int y) {
    YarnCompat.item(ms, YarnCompat.stack(itemId), x, y);
  }

  @Override
  public void itemStack(Object nativeStack, int x, int y) {
    YarnCompat.item(ms, (ItemStack) nativeStack, x, y);
  }

  @Override
  public void itemDecorations(Object nativeStack, int x, int y) {
    YarnCompat.itemDecorations(ms, font, (ItemStack) nativeStack, x, y);
  }

  @Override
  public void playerPreview(int x, int y, int size, float lookX, float lookY) {
    YarnCompat.playerPreview(ms, x, y, size, lookX, lookY);
  }

  @Override
  public void tooltip(List<GuiText> lines, int mouseX, int mouseY) {
    List<Text> list = new ArrayList<>(lines.size());
    for (GuiText t : lines) {
      list.add(backend.toText(t));
    }
    YarnCompat.tooltip(ms, font, list, mouseX, mouseY);
  }

  // Minecraft 1.19 has no scissor stack, so intersect the rectangles here.
  @Override
  public void pushClip(int x, int y, int width, int height) {
    int[] r = {x, y, x + width, y + height};
    int[] top = clips.peek();
    if (top != null) {
      r[0] = Math.max(r[0], top[0]);
      r[1] = Math.max(r[1], top[1]);
      r[2] = Math.min(r[2], top[2]);
      r[3] = Math.min(r[3], top[3]);
    }
    clips.push(r);
    applyClip();
  }

  @Override
  public void popClip() {
    if (!clips.isEmpty()) {
      clips.pop();
    }
    applyClip();
  }

  private void applyClip() {
    Window w = MinecraftClient.getInstance().getWindow();
    int[] r = clips.peek();
    if (r == null) {
      com.mojang.blaze3d.systems.RenderSystem.disableScissor();
      return;
    }
    double s = w.getScaleFactor();
    int px = (int) (r[0] * s);
    int pw = (int) Math.max(0, (r[2] - r[0]) * s);
    int ph = (int) Math.max(0, (r[3] - r[1]) * s);
    int py = (int) (w.getFramebufferHeight() - r[3] * s);
    com.mojang.blaze3d.systems.RenderSystem.enableScissor(px, py, pw, ph);
  }

  @Override
  public void push() {
    YarnCompat.push(ms);
  }

  @Override
  public void pop() {
    YarnCompat.pop(ms);
  }

  @Override
  public void translate(float x, float y) {
    YarnCompat.translate(ms, x, y);
  }

  @Override
  public void scale(float x, float y) {
    YarnCompat.scale(ms, x, y);
  }

  @Override
  public void rotate(float radians) {
    YarnCompat.rotate(ms, radians);
  }

  @Override
  public void beginLayer() {
    YarnCompat.beginLayer(ms);
    layerDepth++;
  }

  @Override
  public void endLayer() {
    if (layerDepth > 0) {
      layerDepth--;
      YarnCompat.endLayer(ms);
    }
  }

  @Override
  public int guiWidth() {
    return MinecraftClient.getInstance().getWindow().getScaledWidth();
  }

  @Override
  public int guiHeight() {
    return MinecraftClient.getInstance().getWindow().getScaledHeight();
  }

  @Override
  public String backendName() {
    return backend.name();
  }

  @Override
  public Object nativeContext() {
    return ms;
  }

  @Override
  public Object nativeFont() {
    return font;
  }
}
