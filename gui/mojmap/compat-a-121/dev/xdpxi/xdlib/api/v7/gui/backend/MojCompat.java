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

/** Version dependent calls for Minecraft 1.21.1 (GuiGraphics, PoseStack). */
final class MojCompat {
  private static final Map<String, ItemStack> STACKS = new HashMap<>();

  private MojCompat() {}

  static String minecraftVersion() {
    return SharedConstants.getCurrentVersion().getName();
  }

  static boolean hasBlur() {
    return true;
  }

  static ResourceLocation id(GuiId id) {
    return ResourceLocation.fromNamespaceAndPath(id.namespace(), id.path());
  }

  static ItemStack stack(String itemId) {
    return STACKS.computeIfAbsent(itemId, key -> new ItemStack(BuiltInRegistries.ITEM.get(id(GuiId.of(key)))));
  }

  static void playerPreview(GuiGraphics g, int x, int y, int size, float lookX, float lookY) {
    Minecraft mc = Minecraft.getInstance();
    if (mc.player == null) {
      throw new UnsupportedOperationException("playerPreview needs a loaded world");
    }
    int cy = y - Math.round(size * 0.9f);
    InventoryScreen.renderEntityInInventoryFollowsMouse(
        g, x, cy, x, cy, size, 0.0625F, lookX, lookY, mc.player);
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

  static void sprite(GuiGraphics g, GuiId sprite, int x, int y, int w, int h) {
    g.blitSprite(id(sprite), x, y, w, h);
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
    return Minecraft.getInstance().getDebugOverlay().showDebugScreen();
  }

  static void cursorToEnd(net.minecraft.client.gui.components.EditBox box) {
    box.moveCursorToEnd(false);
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
