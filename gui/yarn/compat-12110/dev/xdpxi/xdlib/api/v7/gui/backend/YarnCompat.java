package dev.xdpxi.xdlib.api.v7.gui.backend;

import net.minecraft.text.StyleSpriteSource;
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
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Version dependent calls for Minecraft 1.21.10 (render pipelines, 2D matrices). */
final class YarnCompat {
  private static final Map<String, ItemStack> STACKS = new HashMap<>();

  private YarnCompat() {}

  static String minecraftVersion() {
    return SharedConstants.getGameVersion().name();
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
    g.drawText(font, c, x, y, argb, shadow);
    return x + font.getWidth(c);
  }

  static int line(DrawContext g, TextRenderer font, OrderedText c, int x, int y, int argb, boolean shadow) {
    g.drawText(font, c, x, y, argb, shadow);
    return x + font.getWidth(c);
  }

  static void texture(
      DrawContext g, GuiId texture, int x, int y, int w, int h, float u, float v, int rw, int rh, int tw, int th, int tint) {
    g.drawTexture(RenderPipelines.GUI_TEXTURED, id(texture), x, y, u, v, w, h, rw, rh, tw, th, tint);
  }

  static void sprite(DrawContext g, GuiId sprite, int x, int y, int w, int h) {
    g.drawGuiTexture(RenderPipelines.GUI_TEXTURED, id(sprite), x, y, w, h);
  }

  static void item(DrawContext g, ItemStack stack, int x, int y) {
    g.drawItem(stack, x, y);
  }

  static void itemDecorations(DrawContext g, TextRenderer font, ItemStack stack, int x, int y) {
    g.drawStackOverlay(font, stack, x, y);
  }

  static void tooltip(DrawContext g, TextRenderer font, List<Text> lines, int x, int y) {
    g.drawTooltip(font, lines, x, y);
  }

  static void push(DrawContext g) {
    g.getMatrices().pushMatrix();
  }

  static void pop(DrawContext g) {
    g.getMatrices().popMatrix();
  }

  static void translate(DrawContext g, float x, float y) {
    g.getMatrices().translate(x, y);
  }

  static void scale(DrawContext g, float x, float y) {
    g.getMatrices().scale(x, y);
  }

  static void rotate(DrawContext g, float radians) {
    g.getMatrices().rotate(radians);
  }

  static void beginLayer(DrawContext g) {
    g.createNewRootLayer();
  }

  static void endLayer(DrawContext g) {}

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
    return style.withFont(new StyleSpriteSource.Font(id(font)));
  }

  static void playSound(GuiId sound, float volume, float pitch) {
    MinecraftClient.getInstance()
        .getSoundManager()
        .play(PositionedSoundInstance.master(SoundEvent.of(id(sound)), pitch, volume));
  }
}
