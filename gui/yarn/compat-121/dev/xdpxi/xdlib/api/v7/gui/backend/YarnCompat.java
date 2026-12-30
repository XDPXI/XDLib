package dev.xdpxi.xdlib.api.v7.gui.backend;

import net.minecraft.text.Style;
import net.minecraft.sound.SoundEvent;
import net.minecraft.client.sound.PositionedSoundInstance;
import dev.xdpxi.xdlib.api.v7.gui.GuiFeature;
import dev.xdpxi.xdlib.api.v7.gui.GuiId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.SharedConstants;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

/** Version dependent calls for Minecraft 1.21.1 (DrawContext, GUI sprite atlas, blur). */
final class YarnCompat {
  private static final Map<String, ItemStack> STACKS = new HashMap<>();

  private YarnCompat() {}

  static String minecraftVersion() {
    return SharedConstants.getGameVersion().getName();
  }

  static void addFeatures(Set<GuiFeature> features) {
    features.add(GuiFeature.NATIVE_TOOLTIPS);
    features.add(GuiFeature.TEXT_FIELD_HINT);
    features.add(GuiFeature.PLAYER_PREVIEW);
    features.add(GuiFeature.SPRITE_ATLAS);
    features.add(GuiFeature.BLUR_BACKGROUND);
  }

  static Identifier id(GuiId id) {
    return Identifier.of(id.namespace(), id.path());
  }

  static ItemStack stack(String itemId) {
    return STACKS.computeIfAbsent(itemId, key -> new ItemStack(Registries.ITEM.get(id(GuiId.of(key)))));
  }

  static void cursorToEnd(TextFieldWidget box) {
    box.setCursorToEnd(false);
  }

  static int text(DrawContext g, TextRenderer font, Text c, int x, int y, int argb, boolean shadow) {
    return g.drawText(font, c, x, y, argb, shadow);
  }

  static int line(DrawContext g, TextRenderer font, OrderedText c, int x, int y, int argb, boolean shadow) {
    return g.drawText(font, c, x, y, argb, shadow);
  }

  static void texture(
      DrawContext g, GuiId texture, int x, int y, int w, int h, float u, float v, int rw, int rh, int tw, int th, int tint) {
    boolean tinted = tint != -1;
    if (tinted) {
      g.setShaderColor(
          ((tint >> 16) & 0xFF) / 255f,
          ((tint >> 8) & 0xFF) / 255f,
          (tint & 0xFF) / 255f,
          ((tint >>> 24) & 0xFF) / 255f);
    }
    g.drawTexture(id(texture), x, y, w, h, u, v, rw, rh, tw, th);
    if (tinted) {
      g.setShaderColor(1f, 1f, 1f, 1f);
    }
  }

  static void sprite(DrawContext g, GuiId sprite, int x, int y, int w, int h) {
    g.drawGuiTexture(id(sprite), x, y, w, h);
  }

  static void item(DrawContext g, ItemStack stack, int x, int y) {
    g.drawItem(stack, x, y);
  }

  static void itemDecorations(DrawContext g, TextRenderer font, ItemStack stack, int x, int y) {
    g.drawItemInSlot(font, stack, x, y);
  }

  static void tooltip(DrawContext g, TextRenderer font, List<Text> lines, int x, int y) {
    g.drawTooltip(font, lines, x, y);
  }

  static void push(DrawContext g) {
    g.getMatrices().push();
  }

  static void pop(DrawContext g) {
    g.getMatrices().pop();
  }

  static void translate(DrawContext g, float x, float y) {
    g.getMatrices().translate(x, y, 0f);
  }

  static void scale(DrawContext g, float x, float y) {
    g.getMatrices().scale(x, y, 1f);
  }

  static void rotate(DrawContext g, float radians) {
    g.getMatrices().multiply(RotationAxis.POSITIVE_Z.rotation(radians));
  }

  static void beginLayer(DrawContext g) {
    g.getMatrices().push();
    g.getMatrices().translate(0f, 0f, 200f);
  }

  static void endLayer(DrawContext g) {
    g.getMatrices().pop();
  }

  static void playerPreview(DrawContext g, int x, int y, int size, float lookX, float lookY) {
    MinecraftClient mc = MinecraftClient.getInstance();
    if (mc.player == null) {
      throw new UnsupportedOperationException("playerPreview needs a loaded world");
    }
    int cy = y - Math.round(size * 0.9f);
    InventoryScreen.drawEntity(g, x, cy, x, cy, size, 0.0625F, lookX, lookY, mc.player);
  }

  static void setHeight(net.minecraft.client.gui.widget.ClickableWidget widget, int height) {
    widget.setHeight(height);
  }

  static boolean debugOpen() {
    return MinecraftClient.getInstance().inGameHud.getDebugHud().shouldShowDebugHud();
  }

  static Style withFont(Style style, GuiId font) {
    return style.withFont(id(font));
  }

  static void playSound(GuiId sound, float volume, float pitch) {
    MinecraftClient.getInstance()
        .getSoundManager()
        .play(PositionedSoundInstance.master(SoundEvent.of(id(sound)), pitch, volume));
  }
}
