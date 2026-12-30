package dev.xdpxi.xdlib.api.v7.gui.backend;

import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import dev.xdpxi.xdlib.api.v7.gui.GuiId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

/** Version dependent calls for Minecraft 1.21.10 (render pipelines, 2D matrices). */
final class MojCompat {
  private static final Map<String, ItemStack> STACKS = new HashMap<>();

  private MojCompat() {}

  static String minecraftVersion() {
    return SharedConstants.getCurrentVersion().name();
  }

  static boolean hasBlur() {
    return true;
  }

  static ResourceLocation id(GuiId id) {
    return ResourceLocation.fromNamespaceAndPath(id.namespace(), id.path());
  }

  static ItemStack stack(String itemId) {
    return STACKS.computeIfAbsent(itemId, key -> new ItemStack(BuiltInRegistries.ITEM.getValue(id(GuiId.of(key)))));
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
    g.drawString(font, c, x, y, argb, shadow);
    return x + font.width(c);
  }

  static int line(GuiGraphics g, Font font, FormattedCharSequence c, int x, int y, int argb, boolean shadow) {
    g.drawString(font, c, x, y, argb, shadow);
    return x + font.width(c);
  }

  static void texture(
      GuiGraphics g, GuiId texture, int x, int y, int w, int h, float u, float v, int rw, int rh, int tw, int th, int tint) {
    g.blit(RenderPipelines.GUI_TEXTURED, id(texture), x, y, u, v, w, h, rw, rh, tw, th, tint);
  }

  static void sprite(GuiGraphics g, GuiId sprite, int x, int y, int w, int h) {
    g.blitSprite(RenderPipelines.GUI_TEXTURED, id(sprite), x, y, w, h);
  }

  static void item(GuiGraphics g, ItemStack stack, int x, int y) {
    g.renderItem(stack, x, y);
  }

  static void itemDecorations(GuiGraphics g, Font font, ItemStack stack, int x, int y) {
    g.renderItemDecorations(font, stack, x, y);
  }

  static void tooltip(GuiGraphics g, Font font, List<Component> lines, int x, int y) {
    g.setTooltipForNextFrame(font, lines, Optional.empty(), x, y);
  }

  static void push(GuiGraphics g) {
    g.pose().pushMatrix();
  }

  static void pop(GuiGraphics g) {
    g.pose().popMatrix();
  }

  static void translate(GuiGraphics g, float x, float y) {
    g.pose().translate(x, y);
  }

  static void scale(GuiGraphics g, float x, float y) {
    g.pose().scale(x, y);
  }

  static void rotate(GuiGraphics g, float radians) {
    g.pose().rotate(radians);
  }

  static void beginLayer(GuiGraphics g) {
    g.nextStratum();
  }

  static void endLayer(GuiGraphics g) {}

  static boolean debugOpen() {
    return Minecraft.getInstance().getDebugOverlay().showDebugScreen();
  }

  static void cursorToEnd(net.minecraft.client.gui.components.EditBox box) {
    box.moveCursorToEnd(false);
  }

  static Style withFont(Style style, GuiId font) {
    return style.withFont(new FontDescription.Resource(id(font)));
  }

  static void playSound(GuiId sound, float volume, float pitch) {
    Minecraft.getInstance()
        .getSoundManager()
        .play(SimpleSoundInstance.forUI(SoundEvent.createVariableRangeEvent(id(sound)), pitch, volume));
  }
}
