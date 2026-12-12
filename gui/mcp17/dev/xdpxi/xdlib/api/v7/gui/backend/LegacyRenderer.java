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
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.client.renderer.entity.RenderItem;
import org.lwjgl.opengl.GL11;

/**
 * {@link GuiRenderer} for Minecraft 1.7.10. It draws with {@code Gui}, {@code FontRenderer} and
 * {@code GlStateManager}. The native context is the {@link Minecraft} instance, because the game
 * has no matrix stack object.
 */
final class LegacyRenderer implements GuiRenderer {
  private static final RenderItem ITEM_RENDER = new RenderItem();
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
    for (Object line : font.listFormattedStringToWidth(string(text), maxWidth)) {
      font.drawString((String) line, x, y, argb, shadow);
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
    GL11.glEnable(GL11.GL_BLEND);
    GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
    GL11.glColor4f(
        ((tintArgb >> 16) & 0xFF) / 255f,
        ((tintArgb >> 8) & 0xFF) / 255f,
        (tintArgb & 0xFF) / 255f,
        ((tintArgb >>> 24) & 0xFF) / 255f);
    Gui.func_152125_a(
        x, y, u, v, regionWidth, regionHeight, width, height, textureWidth, textureHeight);
    GL11.glColor4f(1f, 1f, 1f, 1f);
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
      Item item = (Item) Item.itemRegistry.getObject(GuiId.of(itemId).toString());
      stack = item == null ? null : new ItemStack(item);
      STACKS.put(itemId, stack);
    }
    return stack;
  }

  private void drawItem(ItemStack stack, int x, int y) {
    if (stack == null) {
      return;
    }
    RenderHelper.enableGUIStandardItemLighting();
    ITEM_RENDER.renderItemAndEffectIntoGUI(font, mc.getTextureManager(), stack, x, y);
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
    ITEM_RENDER.renderItemOverlayIntoGUI(font, mc.getTextureManager(), (ItemStack) nativeStack, x, y, null);
    RenderHelper.disableStandardItemLighting();
  }

  @Override
  public void playerPreview(int x, int y, int size, float lookX, float lookY) {
    if (mc.thePlayer == null) {
      throw new UnsupportedOperationException("playerPreview needs a loaded world");
    }
    GuiInventory.func_147046_a(
        x, y, size, x - lookX, y - Math.round(size * 1.6f) - lookY, mc.thePlayer);
  }

  @Override
  public void tooltip(List<GuiText> lines, int mouseX, int mouseY) {
    List<String> list = new ArrayList<>(lines.size());
    for (GuiText t : lines) {
      list.add(string(t));
    }
    if (mc.currentScreen instanceof HostScreen) {
      ((HostScreen) mc.currentScreen).drawTooltip(list, mouseX, mouseY);
    } else {
      drawPlainTooltip(list, mouseX, mouseY);
    }
    RenderHelper.disableStandardItemLighting();
  }

  /** Draws a tooltip box by hand when no screen is open (HUD), because vanilla needs a screen. */
  private void drawPlainTooltip(List<String> lines, int x, int y) {
    int w = 0;
    for (String line : lines) {
      w = Math.max(w, font.getStringWidth(line));
    }
    int h = lines.size() * (font.FONT_HEIGHT + 1) - 1;
    int bx = x + 12;
    int by = y - 12;
    GL11.glPushMatrix();
    GL11.glTranslatef(0f, 0f, 400f);
    Gui.drawRect(bx - 3, by - 3, bx + w + 3, by + h + 3, 0xF0100010);
    Gui.drawRect(bx - 3, by - 3, bx + w + 3, by - 2, 0x505000FF);
    Gui.drawRect(bx - 3, by + h + 2, bx + w + 3, by + h + 3, 0x5028007F);
    Gui.drawRect(bx - 3, by - 2, bx - 2, by + h + 2, 0x505000FF);
    Gui.drawRect(bx + w + 2, by - 2, bx + w + 3, by + h + 2, 0x5028007F);
    int ty = by;
    for (String line : lines) {
      font.drawStringWithShadow(line, bx, ty, 0xFFFFFFFF);
      ty += font.FONT_HEIGHT + 1;
    }
    GL11.glPopMatrix();
  }

  // Minecraft 1.7.10 has no scissor stack, so intersect the rectangles here.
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
    int s = new ScaledResolution(mc, mc.displayWidth, mc.displayHeight).getScaleFactor();
    int px = r[0] * s;
    int pw = Math.max(0, (r[2] - r[0]) * s);
    int ph = Math.max(0, (r[3] - r[1]) * s);
    int py = mc.displayHeight - r[3] * s;
    GL11.glEnable(GL11.GL_SCISSOR_TEST);
    GL11.glScissor(px, py, pw, ph);
  }

  @Override
  public void push() {
    GL11.glPushMatrix();
  }

  @Override
  public void pop() {
    GL11.glPopMatrix();
  }

  @Override
  public void translate(float x, float y) {
    GL11.glTranslatef(x, y, 0f);
  }

  @Override
  public void scale(float x, float y) {
    GL11.glScalef(x, y, 1f);
  }

  @Override
  public void rotate(float radians) {
    GL11.glRotatef((float) Math.toDegrees(radians), 0f, 0f, 1f);
  }

  @Override
  public void beginLayer() {
    GL11.glPushMatrix();
    GL11.glTranslatef(0f, 0f, 200f);
    layerDepth++;
  }

  @Override
  public void endLayer() {
    if (layerDepth > 0) {
      layerDepth--;
      GL11.glPopMatrix();
    }
  }

  @Override
  public int guiWidth() {
    return new ScaledResolution(mc, mc.displayWidth, mc.displayHeight).getScaledWidth();
  }

  @Override
  public int guiHeight() {
    return new ScaledResolution(mc, mc.displayWidth, mc.displayHeight).getScaledHeight();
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
