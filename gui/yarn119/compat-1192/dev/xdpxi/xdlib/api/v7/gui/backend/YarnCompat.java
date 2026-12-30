package dev.xdpxi.xdlib.api.v7.gui.backend;

import net.minecraft.text.Style;
import net.minecraft.sound.SoundEvent;
import net.minecraft.client.sound.PositionedSoundInstance;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.xdpxi.xdlib.api.v7.gui.GuiFeature;
import dev.xdpxi.xdlib.api.v7.gui.GuiId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.SharedConstants;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawableHelper;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3f;
import net.minecraft.util.registry.Registry;

/** Version dependent calls for Minecraft 1.19.2 (MatrixStack rendering, constructor widgets). */
final class YarnCompat {
  private static final Map<String, ItemStack> STACKS = new HashMap<>();
  private static final Map<Identifier, int[]> SIZES = new HashMap<>();

  private YarnCompat() {}

  static String minecraftVersion() {
    return SharedConstants.getGameVersion().getName();
  }

  static void addFeatures(Set<GuiFeature> features) {
    features.add(GuiFeature.TEXT_FIELD_HINT);
    features.add(GuiFeature.PLAYER_PREVIEW);
  }

  static Identifier id(GuiId id) {
    return new Identifier(id.namespace(), id.path());
  }

  static ItemStack stack(String itemId) {
    return STACKS.computeIfAbsent(itemId, key -> new ItemStack(Registry.ITEM.get(id(GuiId.of(key)))));
  }

  static ClickableWidget button(Text message, int x, int y, int w, int h, Runnable onPress) {
    return new ButtonWidget(x, y, w, h, message, b -> onPress.run());
  }

  /** Minecraft 1.19 widgets have no height setter, so the height stays what it was at creation. */
  static void setBounds(ClickableWidget widget, int x, int y, int w, int h) {
    widget.x = x;
    widget.y = y;
    if (widget.getWidth() != w) {
      widget.setWidth(w);
    }
  }

  /** 1.19.2 buttons only take a tooltip supplier at construction. Drawn tooltips are used instead. */
  static void setTooltip(ClickableWidget widget, Text text) {}

  static void setFocused(ClickableWidget widget, boolean focused) {
    if (widget instanceof TextFieldWidget) {
      ((TextFieldWidget) widget).setTextFieldFocused(focused);
    } else if (widget.isFocused() != focused) {
      widget.changeFocus(true);
    }
  }

  private static final Map<TextFieldWidget, String> HINTS = new java.util.WeakHashMap<>();

  /** 1.19.2 has no placeholder. The completion suggestion looks the same while the field is empty. */
  static void setHint(TextFieldWidget box, Text hint) {
    if (hint == null) {
      HINTS.remove(box);
      box.setSuggestion(null);
    } else {
      HINTS.put(box, hint.getString());
      box.setSuggestion(box.getText().isEmpty() ? hint.getString() : null);
    }
  }

  static void textChanged(TextFieldWidget box, String value) {
    String hint = HINTS.get(box);
    if (hint != null) {
      box.setSuggestion(value.isEmpty() ? hint : null);
    }
  }

  static void texture(
      MatrixStack ms, GuiId texture, int x, int y, int w, int h, float u, float v, int rw, int rh, int tw, int th, int tint) {
    RenderSystem.setShader(GameRenderer::getPositionTexShader);
    RenderSystem.setShaderTexture(0, id(texture));
    RenderSystem.enableBlend();
    RenderSystem.setShaderColor(
        ((tint >> 16) & 0xFF) / 255f,
        ((tint >> 8) & 0xFF) / 255f,
        (tint & 0xFF) / 255f,
        ((tint >>> 24) & 0xFF) / 255f);
    DrawableHelper.drawTexture(ms, x, y, w, h, u, v, rw, rh, tw, th);
    RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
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
  private static int[] textureSize(Identifier tex) {
    return SIZES.computeIfAbsent(
        tex,
        key -> {
          try (java.io.InputStream in = MinecraftClient.getInstance().getResourceManager().getResource(key).orElseThrow().getInputStream()) {
            byte[] head = in.readNBytes(24);
            int w = ((head[16] & 0xFF) << 24) | ((head[17] & 0xFF) << 16) | ((head[18] & 0xFF) << 8) | (head[19] & 0xFF);
            int h = ((head[20] & 0xFF) << 24) | ((head[21] & 0xFF) << 16) | ((head[22] & 0xFF) << 8) | (head[23] & 0xFF);
            return new int[] {Math.max(1, w), Math.max(1, h)};
          } catch (Exception e) {
            return new int[] {16, 16};
          }
        });
  }

  static void item(MatrixStack ms, ItemStack stack, int x, int y) {
    MinecraftClient.getInstance().getItemRenderer().renderInGui(stack, x, y);
  }

  static void itemDecorations(MatrixStack ms, TextRenderer font, ItemStack stack, int x, int y) {
    MinecraftClient.getInstance().getItemRenderer().renderGuiItemOverlay(font, stack, x, y);
  }

  static void tooltip(MatrixStack ms, TextRenderer font, List<Text> lines, int x, int y) {
    Screen screen = MinecraftClient.getInstance().currentScreen;
    if (screen != null) {
      screen.renderTooltip(ms, lines, x, y);
      return;
    }
    // No screen is open (HUD): draw a vanilla looking tooltip box by hand.
    int w = 0;
    for (Text t : lines) {
      w = Math.max(w, font.getWidth(t));
    }
    int h = lines.size() * (font.fontHeight + 1) - 1;
    int bx = x + 12;
    int by = y - 12;
    ms.push();
    ms.translate(0, 0, 400);
    DrawableHelper.fill(ms, bx - 3, by - 3, bx + w + 3, by + h + 3, 0xF0100010);
    DrawableHelper.fill(ms, bx - 3, by - 3, bx + w + 3, by - 2, 0x505000FF);
    DrawableHelper.fill(ms, bx - 3, by + h + 2, bx + w + 3, by + h + 3, 0x5028007F);
    DrawableHelper.fill(ms, bx - 3, by - 2, bx - 2, by + h + 2, 0x505000FF);
    DrawableHelper.fill(ms, bx + w + 2, by - 2, bx + w + 3, by + h + 2, 0x5028007F);
    int ty = by;
    for (Text t : lines) {
      font.drawWithShadow(ms, t, bx, ty, 0xFFFFFFFF);
      ty += font.fontHeight + 1;
    }
    ms.pop();
  }

  // Items draw with the model view stack in 1.19.2, shapes with the given matrix stack. Every
  // transform is applied to both so that both kinds of drawing stay aligned.
  static void push(MatrixStack ms) {
    ms.push();
    RenderSystem.getModelViewStack().push();
  }

  static void pop(MatrixStack ms) {
    ms.pop();
    RenderSystem.getModelViewStack().pop();
    RenderSystem.applyModelViewMatrix();
  }

  static void translate(MatrixStack ms, float x, float y) {
    ms.translate(x, y, 0f);
    RenderSystem.getModelViewStack().translate(x, y, 0f);
    RenderSystem.applyModelViewMatrix();
  }

  static void scale(MatrixStack ms, float x, float y) {
    ms.scale(x, y, 1f);
    RenderSystem.getModelViewStack().scale(x, y, 1f);
    RenderSystem.applyModelViewMatrix();
  }

  static void rotate(MatrixStack ms, float radians) {
    ms.multiply(Vec3f.POSITIVE_Z.getRadialQuaternion(radians));
    RenderSystem.getModelViewStack().multiply(Vec3f.POSITIVE_Z.getRadialQuaternion(radians));
    RenderSystem.applyModelViewMatrix();
  }

  static void beginLayer(MatrixStack ms) {
    push(ms);
    translate(ms, 0f, 0f);
    ms.translate(0f, 0f, 200f);
    RenderSystem.getModelViewStack().translate(0f, 0f, 200f);
    RenderSystem.applyModelViewMatrix();
  }

  static void endLayer(MatrixStack ms) {
    pop(ms);
  }

  static void playerPreview(MatrixStack ms, int x, int y, int size, float lookX, float lookY) {
    MinecraftClient mc = MinecraftClient.getInstance();
    if (mc.player == null) {
      throw new UnsupportedOperationException("playerPreview needs a loaded world");
    }
    InventoryScreen.drawEntity(x, y, size, x - lookX, y - Math.round(size * 1.6f) - lookY, mc.player);
  }

  static Style withFont(Style style, GuiId font) {
    return style.withFont(id(font));
  }

  static void playSound(GuiId sound, float volume, float pitch) {
    MinecraftClient.getInstance()
        .getSoundManager()
        .play(PositionedSoundInstance.master(new SoundEvent(id(sound)), pitch, volume));
  }
}
