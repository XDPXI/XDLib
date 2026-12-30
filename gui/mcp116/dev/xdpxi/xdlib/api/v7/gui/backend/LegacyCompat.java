package dev.xdpxi.xdlib.api.v7.gui.backend;

import net.minecraft.util.SoundEvent;
import net.minecraft.client.audio.SimpleSound;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.xdpxi.xdlib.api.v7.gui.GuiFeature;
import dev.xdpxi.xdlib.api.v7.gui.GuiId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.util.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.inventory.InventoryScreen;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.client.gui.widget.Widget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.util.text.IFormattableTextComponent;
import net.minecraft.util.text.Style;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.vector.Vector3f;
import net.minecraft.util.registry.Registry;

/** Version dependent calls for Minecraft 1.19.2 (MatrixStack rendering, constructor widgets). */
final class LegacyCompat {
  private static final Map<String, ItemStack> STACKS = new HashMap<>();
  private static final Map<ResourceLocation, int[]> SIZES = new HashMap<>();

  private LegacyCompat() {}

  static String minecraftVersion() {
    return SharedConstants.getCurrentVersion().getName();
  }

  static void addFeatures(Set<GuiFeature> features) {
    features.add(GuiFeature.TEXT_FIELD_HINT);
    features.add(GuiFeature.PLAYER_PREVIEW);
  }

  static ResourceLocation id(GuiId id) {
    return new ResourceLocation(id.namespace(), id.path());
  }

  static ItemStack stack(String itemId) {
    return STACKS.computeIfAbsent(itemId, key -> new ItemStack(Registry.ITEM.get(id(GuiId.of(key)))));
  }

  static Widget button(ITextComponent message, int x, int y, int w, int h, Runnable onPress) {
    return new Button(x, y, w, h, message, b -> onPress.run());
  }

  /** Minecraft 1.19 widgets have no height setter, so the height stays what it was at creation. */
  static void setBounds(Widget widget, int x, int y, int w, int h) {
    widget.x = x;
    widget.y = y;
    if (widget.getWidth() != w) {
      widget.setWidth(w);
    }
  }

  /** 1.19.2 buttons only take a tooltip supplier at construction. Drawn tooltips are used instead. */
  static void setTooltip(Widget widget, ITextComponent text) {}

  static void setFocused(Widget widget, boolean focused) {
    if (widget instanceof TextFieldWidget) {
      ((TextFieldWidget) widget).setFocus(focused);
    } else if (widget.isFocused() != focused) {
      widget.changeFocus(true);
    }
  }

  private static final Map<TextFieldWidget, String> HINTS = new java.util.WeakHashMap<>();

  /** 1.19.2 has no placeholder. The completion suggestion looks the same while the field is empty. */
  static void setHint(TextFieldWidget box, ITextComponent hint) {
    if (hint == null) {
      HINTS.remove(box);
      box.setSuggestion(null);
    } else {
      HINTS.put(box, hint.getString());
      box.setSuggestion(box.getValue().isEmpty() ? hint.getString() : null);
    }
  }

  static boolean isHovered(Widget widget) {
    return widget.isHovered();
  }

  static void textChanged(TextFieldWidget box, String value) {
    String hint = HINTS.get(box);
    if (hint != null) {
      box.setSuggestion(value.isEmpty() ? hint : null);
    }
  }

  static void texture(
      MatrixStack ms, GuiId texture, int x, int y, int w, int h, float u, float v, int rw, int rh, int tw, int th, int tint) {
    Minecraft.getInstance().getTextureManager().bind(id(texture));
    RenderSystem.enableBlend();
    RenderSystem.color4f(
        ((tint >> 16) & 0xFF) / 255f,
        ((tint >> 8) & 0xFF) / 255f,
        (tint & 0xFF) / 255f,
        ((tint >>> 24) & 0xFF) / 255f);
    AbstractGui.blit(ms, x, y, w, h, u, v, rw, rh, tw, th);
    RenderSystem.color4f(1f, 1f, 1f, 1f);
  }

  /**
   * Minecraft before 1.20.2 has no GUI sprite atlas. The vanilla button sprites map to the widget
   * texture. Any other sprite loads {@code textures/gui/sprites/<path>.png}.
   */
  static void sprite(MatrixStack ms, GuiId sprite, int x, int y, int w, int h) {
    if ("minecraft".equals(sprite.namespace()) && sprite.path().startsWith("widget/button")) {
      int v = sprite.path().equals("widget/button_disabled") ? 46 : sprite.path().equals("widget/button_highlighted") ? 86 : 66;
      GuiId widgets = GuiId.of("minecraft:textures/gui/widgets.png");
      int half = w / 2;
      texture(ms, widgets, x, y, half, h, 0f, v, 100, 20, 256, 256, -1);
      texture(ms, widgets, x + half, y, w - half, h, 100f, v, 100, 20, 256, 256, -1);
      return;
    }
    GuiId tex = GuiId.of(sprite.namespace(), "textures/gui/sprites/" + sprite.path() + ".png");
    int[] size = textureSize(id(tex));
    texture(ms, tex, x, y, w, h, 0f, 0f, size[0], size[1], size[0], size[1], -1);
  }

  /** Reads width and height from the PNG header of a resource. */
  private static int[] textureSize(ResourceLocation tex) {
    return SIZES.computeIfAbsent(
        tex,
        key -> {
          try (net.minecraft.resources.IResource res = Minecraft.getInstance().getResourceManager().getResource(key);
            java.io.DataInputStream in = new java.io.DataInputStream(res.getInputStream())) {
            byte[] head = new byte[24];
            in.readFully(head);
            int w = ((head[16] & 0xFF) << 24) | ((head[17] & 0xFF) << 16) | ((head[18] & 0xFF) << 8) | (head[19] & 0xFF);
            int h = ((head[20] & 0xFF) << 24) | ((head[21] & 0xFF) << 16) | ((head[22] & 0xFF) << 8) | (head[23] & 0xFF);
            return new int[] {Math.max(1, w), Math.max(1, h)};
          } catch (Exception e) {
            return new int[] {16, 16};
          }
        });
  }

  static void item(MatrixStack ms, ItemStack stack, int x, int y) {
    Minecraft.getInstance().getItemRenderer().renderGuiItem(stack, x, y);
  }

  static void itemDecorations(MatrixStack ms, FontRenderer font, ItemStack stack, int x, int y) {
    Minecraft.getInstance().getItemRenderer().renderGuiItemDecorations(font, stack, x, y);
  }

  static void tooltip(MatrixStack ms, FontRenderer font, List<ITextComponent> lines, int x, int y) {
    Screen screen = Minecraft.getInstance().screen;
    if (screen != null) {
      screen.renderComponentTooltip(ms, lines, x, y);
      return;
    }
    // No screen is open (HUD): draw a vanilla looking tooltip box by hand.
    int w = 0;
    for (ITextComponent t : lines) {
      w = Math.max(w, font.width(t));
    }
    int h = lines.size() * (font.lineHeight + 1) - 1;
    int bx = x + 12;
    int by = y - 12;
    ms.pushPose();
    ms.translate(0, 0, 400);
    AbstractGui.fill(ms, bx - 3, by - 3, bx + w + 3, by + h + 3, 0xF0100010);
    AbstractGui.fill(ms, bx - 3, by - 3, bx + w + 3, by - 2, 0x505000FF);
    AbstractGui.fill(ms, bx - 3, by + h + 2, bx + w + 3, by + h + 3, 0x5028007F);
    AbstractGui.fill(ms, bx - 3, by - 2, bx - 2, by + h + 2, 0x505000FF);
    AbstractGui.fill(ms, bx + w + 2, by - 2, bx + w + 3, by + h + 2, 0x5028007F);
    int ty = by;
    for (ITextComponent t : lines) {
      font.drawShadow(ms, t, bx, ty, 0xFFFFFFFF);
      ty += font.lineHeight + 1;
    }
    ms.popPose();
  }

  // Items draw with the global GL matrix in 1.16.5, shapes with the given matrix stack. Every
  // transform is applied to both so that both kinds of drawing stay aligned.
  static void push(MatrixStack ms) {
    ms.pushPose();
    RenderSystem.pushMatrix();
  }

  static void pop(MatrixStack ms) {
    ms.popPose();
    RenderSystem.popMatrix();
  }

  static void translate(MatrixStack ms, float x, float y) {
    ms.translate(x, y, 0f);
    RenderSystem.translatef(x, y, 0f);
  }

  static void scale(MatrixStack ms, float x, float y) {
    ms.scale(x, y, 1f);
    RenderSystem.scalef(x, y, 1f);
  }

  static void rotate(MatrixStack ms, float radians) {
    ms.mulPose(Vector3f.ZP.rotation(radians));
    RenderSystem.rotatef((float) Math.toDegrees(radians), 0f, 0f, 1f);
  }

  static void beginLayer(MatrixStack ms) {
    push(ms);
    ms.translate(0f, 0f, 200f);
    RenderSystem.translatef(0f, 0f, 200f);
  }

  static void endLayer(MatrixStack ms) {
    pop(ms);
  }

  static void playerPreview(MatrixStack ms, int x, int y, int size, float lookX, float lookY) {
    Minecraft mc = Minecraft.getInstance();
    if (mc.player == null) {
      throw new UnsupportedOperationException("playerPreview needs a loaded world");
    }
    InventoryScreen.renderEntityInInventory(x, y, size, x - lookX, y - Math.round(size * 1.6f) - lookY, mc.player);
  }

  static ITextComponent empty() {
    return new StringTextComponent("");
  }

  static IFormattableTextComponent literal(String text) {
    return new StringTextComponent(text);
  }

  static IFormattableTextComponent translatable(String key, Object[] args) {
    return new TranslationTextComponent(key, args);
  }

  static Style withColor(Style style, int rgb) {
    return style.withColor(net.minecraft.util.text.Color.fromRgb(rgb));
  }

  static Style withFont(Style style, GuiId font) {
    return style.withFont(new ResourceLocation(font.namespace(), font.path()));
  }

  static void playSound(GuiId id, float volume, float pitch) {
    Minecraft.getInstance()
        .getSoundManager()
        .play(
            SimpleSound.forUI(
                new SoundEvent(new ResourceLocation(id.namespace(), id.path())), pitch, volume));
  }
}
