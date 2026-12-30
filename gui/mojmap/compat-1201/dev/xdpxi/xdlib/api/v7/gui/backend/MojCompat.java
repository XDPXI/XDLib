package dev.xdpxi.xdlib.api.v7.gui.backend;

import net.minecraft.network.chat.Style;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import com.mojang.math.Axis;
import dev.xdpxi.xdlib.api.v7.gui.GuiId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

/** Version dependent calls for Minecraft 1.20.1 (GuiGraphics without a GUI sprite atlas). */
final class MojCompat {
  private static final Map<String, ItemStack> STACKS = new HashMap<>();

  private MojCompat() {}

  static String minecraftVersion() {
    return SharedConstants.getCurrentVersion().getName();
  }

  static boolean hasBlur() {
    return false;
  }

  static ResourceLocation id(GuiId id) {
    return new ResourceLocation(id.namespace(), id.path());
  }

  static ItemStack stack(String itemId) {
    return STACKS.computeIfAbsent(itemId, key -> new ItemStack(BuiltInRegistries.ITEM.get(id(GuiId.of(key)))));
  }

  static void playerPreview(GuiGraphics g, int x, int y, int size, float lookX, float lookY) {
    Minecraft mc = Minecraft.getInstance();
    if (mc.player == null) {
      throw new UnsupportedOperationException("playerPreview needs a loaded world");
    }
    InventoryScreen.renderEntityInInventoryFollowsMouse(
        g, x, y, size, x - lookX, y - Math.round(size * 1.6f) - lookY, mc.player);
  }

  static int text(GuiGraphics g, Font font, Component c, int x, int y, int argb, boolean shadow) {
    return g.drawString(font, c, x, y, argb, shadow);
  }

  static int line(GuiGraphics g, Font font, FormattedCharSequence c, int x, int y, int argb, boolean shadow) {
    return g.drawString(font, c, x, y, argb, shadow);
  }

  static void texture(
      GuiGraphics g, GuiId texture, int x, int y, int w, int h, float u, float v, int rw, int rh, int tw, int th, int tint) {
    boolean tinted = tint != -1;
    if (tinted) {
      g.setColor(
          ((tint >> 16) & 0xFF) / 255f,
          ((tint >> 8) & 0xFF) / 255f,
          (tint & 0xFF) / 255f,
          ((tint >>> 24) & 0xFF) / 255f);
    }
    g.blit(id(texture), x, y, w, h, u, v, rw, rh, tw, th);
    if (tinted) {
      g.setColor(1f, 1f, 1f, 1f);
    }
  }

  /**
   * Minecraft before 1.20.2 has no GUI sprite atlas. The vanilla button sprites map to the widget
   * texture. Any other sprite loads {@code textures/gui/sprites/<path>.png}.
   */
  static void sprite(GuiGraphics g, GuiId sprite, int x, int y, int w, int h) {
    if ("minecraft".equals(sprite.namespace()) && sprite.path().startsWith("widget/button")) {
      int v =
          sprite.path().equals("widget/button_disabled")
              ? 46
              : sprite.path().equals("widget/button_highlighted") ? 86 : 66;
      ResourceLocation widgets = new ResourceLocation("textures/gui/widgets.png");
      int half = w / 2;
      g.blit(widgets, x, y, half, h, 0f, v, 100, 20, 256, 256);
      g.blit(widgets, x + half, y, w - half, h, 100f, v, 100, 20, 256, 256);
      return;
    }
    ResourceLocation tex =
        new ResourceLocation(sprite.namespace(), "textures/gui/sprites/" + sprite.path() + ".png");
    int[] size = textureSize(tex);
    g.blit(tex, x, y, w, h, 0f, 0f, size[0], size[1], size[0], size[1]);
  }

  private static final Map<ResourceLocation, int[]> SIZES = new HashMap<>();

  /** Reads width and height from the PNG header of a resource. */
  private static int[] textureSize(ResourceLocation tex) {
    return SIZES.computeIfAbsent(
        tex,
        key -> {
          try (java.io.InputStream in =
              Minecraft.getInstance().getResourceManager().getResourceOrThrow(key).open()) {
            byte[] head = in.readNBytes(24);
            int w = ((head[16] & 0xFF) << 24) | ((head[17] & 0xFF) << 16) | ((head[18] & 0xFF) << 8) | (head[19] & 0xFF);
            int h = ((head[20] & 0xFF) << 24) | ((head[21] & 0xFF) << 16) | ((head[22] & 0xFF) << 8) | (head[23] & 0xFF);
            return new int[] {Math.max(1, w), Math.max(1, h)};
          } catch (Exception e) {
            return new int[] {16, 16};
          }
        });
  }

  static void item(GuiGraphics g, ItemStack stack, int x, int y) {
    g.renderItem(stack, x, y);
  }

  static void itemDecorations(GuiGraphics g, Font font, ItemStack stack, int x, int y) {
    g.renderItemDecorations(font, stack, x, y);
  }

  static void tooltip(GuiGraphics g, Font font, List<Component> lines, int x, int y) {
    g.renderComponentTooltip(font, lines, x, y);
  }

  static void push(GuiGraphics g) {
    g.pose().pushPose();
  }

  static void pop(GuiGraphics g) {
    g.pose().popPose();
  }

  static void translate(GuiGraphics g, float x, float y) {
    g.pose().translate(x, y, 0f);
  }

  static void scale(GuiGraphics g, float x, float y) {
    g.pose().scale(x, y, 1f);
  }

  static void rotate(GuiGraphics g, float radians) {
    g.pose().mulPose(Axis.ZP.rotation(radians));
  }

  static void beginLayer(GuiGraphics g) {
    g.pose().pushPose();
    g.pose().translate(0f, 0f, 200f);
  }

  static void endLayer(GuiGraphics g) {
    g.pose().popPose();
  }

  static boolean debugOpen() {
    return Minecraft.getInstance().options.renderDebug;
  }

  static void cursorToEnd(net.minecraft.client.gui.components.EditBox box) {
    box.moveCursorToEnd();
  }

  static Style withFont(Style style, GuiId font) {
    return style.withFont(id(font));
  }

  static void playSound(GuiId sound, float volume, float pitch) {
    Minecraft.getInstance()
        .getSoundManager()
        .play(SimpleSoundInstance.forUI(SoundEvent.createVariableRangeEvent(id(sound)), pitch, volume));
  }
}
