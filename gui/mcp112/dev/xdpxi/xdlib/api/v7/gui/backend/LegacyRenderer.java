package dev.xdpxi.xdlib.api.v7.gui.backend;

import dev.xdpxi.xdlib.api.v7.gui.GuiId;
import dev.xdpxi.xdlib.api.v7.gui.GuiRenderer;
import dev.xdpxi.xdlib.api.v7.gui.GuiText;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.client.config.GuiUtils;
import org.lwjgl.opengl.GL11;

/**
 * {@link GuiRenderer} for Minecraft 1.12.2. It draws with {@code Gui}, {@code FontRenderer} and
 * {@code GlStateManager}. The native context is the {@link Minecraft} instance, because the game
 * has no matrix stack object.
 */
final class LegacyRenderer implements GuiRenderer {
  private static final Map<String, ItemStack> STACKS = new HashMap<>();
  private static final Map<ResourceLocation, int[]> SIZES = new HashMap<>();

  private final LegacyBackend backend;
  private final Minecraft mc = Minecraft.getMinecraft();
  private final FontRenderer font = mc.fontRenderer;
  private final Deque<int[]> clips = new ArrayDeque<>();
  private int layerDepth;

  LegacyRenderer(LegacyBackend backend) {
    this.backend = backend;
  }

  @Override
  public void fill(int x1, int y1, int x2, int y2, int argb) {
    Gui.drawRect(x1, y1, x2, y2, argb);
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
      Gui.drawRect(x1, y1 + i, x2, y1 + i + 1, a << 24 | r << 16 | g << 8 | b);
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

  private String string(GuiText text) {
    return backend.toText(text).getFormattedText();
  }

  @Override
  public int text(GuiText text, int x, int y, int argb, boolean shadow) {
    return font.drawString(string(text), x, y, argb, shadow);
  }

  @Override
  public int wrappedText(GuiText text, int x, int y, int maxWidth, int argb, boolean shadow) {
    for (String line : font.listFormattedStringToWidth(string(text), maxWidth)) {
      font.drawString(line, x, y, argb, shadow);
      y += font.FONT_HEIGHT;
    }
    return y;
  }

  @Override
  public int textWidth(GuiText text) {
    return font.getStringWidth(string(text));
  }

  @Override
  public int lineHeight() {
    return font.FONT_HEIGHT;
  }

  @Override
  public int wrappedLineCount(GuiText text, int maxWidth) {
    return font.listFormattedStringToWidth(string(text), maxWidth).size();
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
    mc.getTextureManager().bindTexture(id(texture));
    GlStateManager.enableBlend();
    GlStateManager.tryBlendFuncSeparate(
        GlStateManager.SourceFactor.SRC_ALPHA,
        GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
        GlStateManager.SourceFactor.ONE,
        GlStateManager.DestFactor.ZERO);
    GlStateManager.color(
        ((tintArgb >> 16) & 0xFF) / 255f,
        ((tintArgb >> 8) & 0xFF) / 255f,
        (tintArgb & 0xFF) / 255f,
        ((tintArgb >>> 24) & 0xFF) / 255f);
    Gui.drawScaledCustomSizeModalRect(
        x, y, u, v, regionWidth, regionHeight, width, height, textureWidth, textureHeight);
    GlStateManager.color(1f, 1f, 1f, 1f);
  }

  /**
   * Minecraft before 1.20.2 has no GUI sprite atlas. The vanilla button sprites map to the widget
   * texture. Any other sprite loads {@code textures/gui/sprites/<path>.png}.
   */
  @Override
  public void sprite(GuiId sprite, int x, int y, int width, int height) {
    if ("minecraft".equals(sprite.namespace()) && sprite.path().startsWith("widget/button")) {
      int v =
          sprite.path().equals("widget/button_disabled")
              ? 46
              : sprite.path().equals("widget/button_highlighted") ? 86 : 66;
      GuiId widgets = GuiId.of("minecraft:textures/gui/widgets.png");
      int half = width / 2;
      texture(widgets, x, y, half, height, 0f, v, 100, 20, 256, 256, -1);
      texture(widgets, x + half, y, width - half, height, 100f, v, 100, 20, 256, 256, -1);
      return;
    }
    GuiId tex = GuiId.of(sprite.namespace(), "textures/gui/sprites/" + sprite.path() + ".png");
    int[] size = textureSize(id(tex));
    texture(tex, x, y, width, height, 0f, 0f, size[0], size[1], size[0], size[1], -1);
  }

  private static ResourceLocation id(GuiId id) {
    return new ResourceLocation(id.namespace(), id.path());
  }

  /** Reads width and height from the PNG header of a resource. */
  private int[] textureSize(ResourceLocation tex) {
    int[] cached = SIZES.get(tex);
    if (cached != null) {
      return cached;
    }
    int[] size = {16, 16};
    try (java.io.DataInputStream in =
        new java.io.DataInputStream(mc.getResourceManager().getResource(tex).getInputStream())) {
      byte[] head = new byte[24];
      in.readFully(head);
      int w = ((head[16] & 0xFF) << 24) | ((head[17] & 0xFF) << 16) | ((head[18] & 0xFF) << 8) | (head[19] & 0xFF);
      int h = ((head[20] & 0xFF) << 24) | ((head[21] & 0xFF) << 16) | ((head[22] & 0xFF) << 8) | (head[23] & 0xFF);
      size = new int[] {Math.max(1, w), Math.max(1, h)};
    } catch (Exception ignored) {
      // Keep the 16 by 16 fallback.
    }
    SIZES.put(tex, size);
    return size;
  }

  private static ItemStack stack(String itemId) {
    ItemStack stack = STACKS.get(itemId);
    if (stack == null) {
      Item item = Item.REGISTRY.getObject(id(GuiId.of(itemId)));
      stack = item == null ? ItemStack.EMPTY : new ItemStack(item);
      STACKS.put(itemId, stack);
    }
    return stack;
  }

  private void drawItem(ItemStack stack, int x, int y) {
    RenderHelper.enableGUIStandardItemLighting();
    mc.getRenderItem().renderItemAndEffectIntoGUI(stack, x, y);
    RenderHelper.disableStandardItemLighting();
  }

  @Override
  public void item(String itemId, int x, int y) {
    drawItem(stack(itemId), x, y);
  }

  @Override
  public void itemStack(Object nativeStack, int x, int y) {
    drawItem((ItemStack) nativeStack, x, y);
  }

  @Override
  public void itemDecorations(Object nativeStack, int x, int y) {
    RenderHelper.enableGUIStandardItemLighting();
    mc.getRenderItem().renderItemOverlays(font, (ItemStack) nativeStack, x, y);
    RenderHelper.disableStandardItemLighting();
  }

  @Override
  public void playerPreview(int x, int y, int size, float lookX, float lookY) {
    if (mc.player == null) {
      throw new UnsupportedOperationException("playerPreview needs a loaded world");
    }
    GuiInventory.drawEntityOnScreen(
        x, y, size, x - lookX, y - Math.round(size * 1.6f) - lookY, mc.player);
  }

  @Override
  public void tooltip(List<GuiText> lines, int mouseX, int mouseY) {
    List<String> list = new ArrayList<>(lines.size());
    for (GuiText t : lines) {
      list.add(string(t));
    }
    ScaledResolution res = new ScaledResolution(mc);
    GuiUtils.drawHoveringText(
        list, mouseX, mouseY, res.getScaledWidth(), res.getScaledHeight(), -1, font);
    RenderHelper.disableStandardItemLighting();
  }

  // Minecraft 1.12.2 has no scissor stack, so intersect the rectangles here.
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
    int[] r = clips.peek();
    if (r == null) {
      GL11.glDisable(GL11.GL_SCISSOR_TEST);
      return;
    }
    int s = new ScaledResolution(mc).getScaleFactor();
    int px = r[0] * s;
    int pw = Math.max(0, (r[2] - r[0]) * s);
    int ph = Math.max(0, (r[3] - r[1]) * s);
    int py = mc.displayHeight - r[3] * s;
    GL11.glEnable(GL11.GL_SCISSOR_TEST);
    GL11.glScissor(px, py, pw, ph);
  }

  @Override
  public void push() {
    GlStateManager.pushMatrix();
  }

  @Override
  public void pop() {
    GlStateManager.popMatrix();
  }

  @Override
  public void translate(float x, float y) {
    GlStateManager.translate(x, y, 0f);
  }

  @Override
  public void scale(float x, float y) {
    GlStateManager.scale(x, y, 1f);
  }

  @Override
  public void rotate(float radians) {
    GlStateManager.rotate((float) Math.toDegrees(radians), 0f, 0f, 1f);
  }

  @Override
  public void beginLayer() {
    GlStateManager.pushMatrix();
    GlStateManager.translate(0f, 0f, 200f);
    layerDepth++;
  }

  @Override
  public void endLayer() {
    if (layerDepth > 0) {
      layerDepth--;
      GlStateManager.popMatrix();
    }
  }

  @Override
  public int guiWidth() {
    return new ScaledResolution(mc).getScaledWidth();
  }

  @Override
  public int guiHeight() {
    return new ScaledResolution(mc).getScaledHeight();
  }

  @Override
  public String backendName() {
    return backend.name();
  }

  @Override
  public Object nativeContext() {
    return mc;
  }

  @Override
  public Object nativeFont() {
    return font;
  }
}
