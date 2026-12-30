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

/** Version dependent calls for Minecraft 1.20.1 (DrawContext without a GUI sprite atlas). */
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
  }

  static Identifier id(GuiId id) {
    return new Identifier(id.namespace(), id.path());
  }

  static ItemStack stack(String itemId) {
    return STACKS.computeIfAbsent(itemId, key -> new ItemStack(Registries.ITEM.get(id(GuiId.of(key)))));
  }

  static void cursorToEnd(TextFieldWidget box) {
    box.setCursorToEnd();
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

  /**
   * Minecraft before 1.20.2 has no GUI sprite atlas. The vanilla button sprites map to the widget
   * texture. Any other sprite loads {@code textures/gui/sprites/<path>.png}.
   */
  static void sprite(DrawContext g, GuiId sprite, int x, int y, int w, int h) {
    if ("minecraft".equals(sprite.namespace()) && sprite.path().startsWith("widget/button")) {
      int v = sprite.path().equals("widget/button_disabled") ? 46 : sprite.path().equals("widget/button_highlighted") ? 86 : 66;
      Identifier widgets = new Identifier("textures/gui/widgets.png");
      int half = w / 2;
      g.drawTexture(widgets, x, y, half, h, 0f, v, 100, 20, 256, 256);
      g.drawTexture(widgets, x + half, y, w - half, h, 100f, v, 100, 20, 256, 256);
      return;
    }
    Identifier tex = new Identifier(sprite.namespace(), "textures/gui/sprites/" + sprite.path() + ".png");
    int[] size = textureSize(tex);
    g.drawTexture(tex, x, y, w, h, 0f, 0f, size[0], size[1], size[0], size[1]);
  }

  private static final Map<Identifier, int[]> SIZES = new HashMap<>();

  /** Reads width and height from the PNG header of a resource. */
  private static int[] textureSize(Identifier tex) {
    return SIZES.computeIfAbsent(
        tex,
        key -> {
          try (java.io.InputStream in =
              MinecraftClient.getInstance().getResourceManager().getResource(key).orElseThrow().getInputStream()) {
            byte[] head = in.readNBytes(24);
            int w = ((head[16] & 0xFF) << 24) | ((head[17] & 0xFF) << 16) | ((head[18] & 0xFF) << 8) | (head[19] & 0xFF);
            int h = ((head[20] & 0xFF) << 24) | ((head[21] & 0xFF) << 16) | ((head[22] & 0xFF) << 8) | (head[23] & 0xFF);
            return new int[] {Math.max(1, w), Math.max(1, h)};
          } catch (Exception e) {
            return new int[] {16, 16};
          }
        });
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
    InventoryScreen.drawEntity(g, x, y, size, x - lookX, y - Math.round(size * 1.6f) - lookY, mc.player);
  }

  /** 1.20.1 has no setHeight on widgets, so the height stays what it was at creation. */
  static void setHeight(net.minecraft.client.gui.widget.ClickableWidget widget, int height) {}

  static boolean debugOpen() {
    return MinecraftClient.getInstance().options.debugEnabled;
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
