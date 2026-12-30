package dev.xdpxi.xdlib.api.v7.gui.backend;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.xdpxi.xdlib.api.v7.gui.GuiFeature;
import dev.xdpxi.xdlib.api.v7.gui.GuiId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.renderer.GameRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import com.mojang.math.Vector3f;
import net.minecraft.core.Registry;

/** Version dependent calls for Minecraft 1.19.2 (PoseStack rendering, constructor widgets). */
final class MojCompat {
  private static final Map<String, ItemStack> STACKS = new HashMap<>();
  private static final Map<ResourceLocation, int[]> SIZES = new HashMap<>();

  private MojCompat() {}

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

  static AbstractWidget button(Component message, int x, int y, int w, int h, Runnable onPress) {
    return new Button(x, y, w, h, message, b -> onPress.run());
  }

  /** Minecraft 1.19 widgets have no height setter, so the height stays what it was at creation. */
  static void setBounds(AbstractWidget widget, int x, int y, int w, int h) {
    widget.x = x;
    widget.y = y;
    if (widget.getWidth() != w) {
      widget.setWidth(w);
    }
  }

  /** 1.19.2 buttons only take a tooltip supplier at construction. Drawn tooltips are used instead. */
  static void setTooltip(AbstractWidget widget, Component text) {}

  static void setFocused(AbstractWidget widget, boolean focused) {
    if (widget instanceof EditBox) {
      ((EditBox) widget).setFocus(focused);
    } else if (widget.isFocused() != focused) {
      widget.changeFocus(true);
    }
  }

  private static final Map<EditBox, String> HINTS = new java.util.WeakHashMap<>();

  /** 1.19.2 has no placeholder. The completion suggestion looks the same while the field is empty. */
  static void setHint(EditBox box, Component hint) {
    if (hint == null) {
      HINTS.remove(box);
      box.setSuggestion(null);
    } else {
      HINTS.put(box, hint.getString());
      box.setSuggestion(box.getValue().isEmpty() ? hint.getString() : null);
    }
  }

  static boolean isHovered(AbstractWidget widget) {
    return widget.isHoveredOrFocused() && !widget.isFocused() || widget.isMouseOver(
        Minecraft.getInstance().mouseHandler.xpos() * Minecraft.getInstance().getWindow().getGuiScaledWidth()
            / Minecraft.getInstance().getWindow().getScreenWidth(),
        Minecraft.getInstance().mouseHandler.ypos() * Minecraft.getInstance().getWindow().getGuiScaledHeight()
            / Minecraft.getInstance().getWindow().getScreenHeight());
  }

  static void textChanged(EditBox box, String value) {
    String hint = HINTS.get(box);
    if (hint != null) {
      box.setSuggestion(value.isEmpty() ? hint : null);
    }
  }

  static void texture(
      PoseStack ms, GuiId texture, int x, int y, int w, int h, float u, float v, int rw, int rh, int tw, int th, int tint) {
    RenderSystem.setShader(GameRenderer::getPositionTexShader);
    RenderSystem.setShaderTexture(0, id(texture));
    RenderSystem.enableBlend();
    RenderSystem.setShaderColor(
        ((tint >> 16) & 0xFF) / 255f,
        ((tint >> 8) & 0xFF) / 255f,
        (tint & 0xFF) / 255f,
        ((tint >>> 24) & 0xFF) / 255f);
    GuiComponent.blit(ms, x, y, w, h, u, v, rw, rh, tw, th);
    RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
  }

  /**
   * Minecraft before 1.20.2 has no GUI sprite atlas. The vanilla button sprites map to the widget
   * texture. Any other sprite loads {@code textures/gui/sprites/<path>.png}.
   */
  static void sprite(PoseStack ms, GuiId sprite, int x, int y, int w, int h) {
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
          try (java.io.InputStream in =
              Minecraft.getInstance().getResourceManager().getResource(key).orElseThrow().open()) {
            byte[] head = in.readNBytes(24);
            int w = ((head[16] & 0xFF) << 24) | ((head[17] & 0xFF) << 16) | ((head[18] & 0xFF) << 8) | (head[19] & 0xFF);
            int h = ((head[20] & 0xFF) << 24) | ((head[21] & 0xFF) << 16) | ((head[22] & 0xFF) << 8) | (head[23] & 0xFF);
            return new int[] {Math.max(1, w), Math.max(1, h)};
          } catch (Exception e) {
            return new int[] {16, 16};
          }
        });
  }

  static void item(PoseStack ms, ItemStack stack, int x, int y) {
    Minecraft.getInstance().getItemRenderer().renderGuiItem(stack, x, y);
  }

  static void itemDecorations(PoseStack ms, Font font, ItemStack stack, int x, int y) {
    Minecraft.getInstance().getItemRenderer().renderGuiItemDecorations(font, stack, x, y);
  }

  static void tooltip(PoseStack ms, Font font, List<Component> lines, int x, int y) {
    Screen screen = Minecraft.getInstance().screen;
    if (screen != null) {
      screen.renderComponentTooltip(ms, lines, x, y);
      return;
    }
    // No screen is open (HUD): draw a vanilla looking tooltip box by hand.
    int w = 0;
    for (Component t : lines) {
      w = Math.max(w, font.width(t));
    }
    int h = lines.size() * (font.lineHeight + 1) - 1;
    int bx = x + 12;
    int by = y - 12;
    ms.pushPose();
    ms.translate(0, 0, 400);
    GuiComponent.fill(ms, bx - 3, by - 3, bx + w + 3, by + h + 3, 0xF0100010);
    GuiComponent.fill(ms, bx - 3, by - 3, bx + w + 3, by - 2, 0x505000FF);
    GuiComponent.fill(ms, bx - 3, by + h + 2, bx + w + 3, by + h + 3, 0x5028007F);
    GuiComponent.fill(ms, bx - 3, by - 2, bx - 2, by + h + 2, 0x505000FF);
    GuiComponent.fill(ms, bx + w + 2, by - 2, bx + w + 3, by + h + 2, 0x5028007F);
    int ty = by;
    for (Component t : lines) {
      font.drawShadow(ms, t, bx, ty, 0xFFFFFFFF);
      ty += font.lineHeight + 1;
    }
    ms.popPose();
  }

  // Items draw with the model view stack in 1.19.2, shapes with the given matrix stack. Every
  // transform is applied to both so that both kinds of drawing stay aligned.
  static void push(PoseStack ms) {
    ms.pushPose();
    RenderSystem.getModelViewStack().pushPose();
  }

  static void pop(PoseStack ms) {
    ms.popPose();
    RenderSystem.getModelViewStack().popPose();
    RenderSystem.applyModelViewMatrix();
  }

  static void translate(PoseStack ms, float x, float y) {
    ms.translate(x, y, 0f);
    RenderSystem.getModelViewStack().translate(x, y, 0f);
    RenderSystem.applyModelViewMatrix();
  }

  static void scale(PoseStack ms, float x, float y) {
    ms.scale(x, y, 1f);
    RenderSystem.getModelViewStack().scale(x, y, 1f);
    RenderSystem.applyModelViewMatrix();
  }

  static void rotate(PoseStack ms, float radians) {
    ms.mulPose(Vector3f.ZP.rotation(radians));
    RenderSystem.getModelViewStack().mulPose(Vector3f.ZP.rotation(radians));
    RenderSystem.applyModelViewMatrix();
  }

  static void beginLayer(PoseStack ms) {
    push(ms);
    translate(ms, 0f, 0f);
    ms.translate(0f, 0f, 200f);
    RenderSystem.getModelViewStack().translate(0f, 0f, 200f);
    RenderSystem.applyModelViewMatrix();
  }

  static void endLayer(PoseStack ms) {
    pop(ms);
  }

  static void playerPreview(PoseStack ms, int x, int y, int size, float lookX, float lookY) {
    Minecraft mc = Minecraft.getInstance();
    if (mc.player == null) {
      throw new UnsupportedOperationException("playerPreview needs a loaded world");
    }
    InventoryScreen.renderEntityInInventory(x, y, size, x - lookX, y - Math.round(size * 1.6f) - lookY, mc.player);
  }

  static Component empty() {
    return Component.empty();
  }

  static MutableComponent literal(String text) {
    return Component.literal(text);
  }

  static MutableComponent translatable(String key, Object[] args) {
    return Component.translatable(key, args);
  }

  static Style withColor(Style style, int rgb) {
    return style.withColor(rgb);
  }

  static Style withFont(Style style, GuiId font) {
    return style.withFont(id(font));
  }

  static void playSound(GuiId sound, float volume, float pitch) {
    Minecraft.getInstance()
        .getSoundManager()
        .play(SimpleSoundInstance.forUI(new SoundEvent(id(sound)), pitch, volume));
  }
}
