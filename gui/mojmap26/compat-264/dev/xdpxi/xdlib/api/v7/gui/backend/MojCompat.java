package dev.xdpxi.xdlib.api.v7.gui.backend;

import net.minecraft.core.Holder;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import dev.xdpxi.xdlib.api.v7.gui.GuiId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.social.EntityPortraitWidget;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

/** Version dependent calls for Minecraft 26.4 (GuiGraphicsExtractor, GuiPipeline). */
final class MojCompat {
  private static final Map<String, ItemStack> STACKS = new HashMap<>();

  private MojCompat() {}

  static String minecraftVersion() {
    return SharedConstants.getCurrentVersion().name();
  }

  static boolean hasBlur() {
    return true;
  }

  static Identifier id(GuiId id) {
    return Identifier.fromNamespaceAndPath(id.namespace(), id.path());
  }

  static ItemStack stack(String itemId) {
    return STACKS.computeIfAbsent(itemId, key -> new ItemStack(BuiltInRegistries.ITEM.getValue(id(GuiId.of(key)))));
  }

  static void playerPreview(GuiGraphicsExtractor g, int x, int y, int size, float lookX, float lookY) {
    Minecraft mc = Minecraft.getInstance();
    if (mc.player == null) {
      throw new UnsupportedOperationException("playerPreview needs a loaded world");
    }
    // 26.4 follows the real mouse pointer. The look point cannot be set any more.
    int cy = y - Math.round(size * 0.9f);
    EntityPortraitWidget.extractEntityInInventoryFollowsMouse(g, x, cy, x, cy, (float) size, 0.0625F, mc.player);
  }

  static int text(GuiGraphicsExtractor g, Font font, Component c, int x, int y, int argb, boolean shadow) {
    g.text(font, c, x, y, argb, shadow);
    return x + font.width(c);
  }

  static int line(GuiGraphicsExtractor g, Font font, FormattedCharSequence c, int x, int y, int argb, boolean shadow) {
    g.text(font, c, x, y, argb, shadow);
    return x + font.width(c);
  }

  static void texture(
      GuiGraphicsExtractor g, GuiId texture, int x, int y, int w, int h, float u, float v, int rw, int rh, int tw, int th, int tint) {
    g.blit(GuiPipeline.TEXTURED, id(texture), x, y, u, v, w, h, rw, rh, tw, th, tint);
  }

  static void sprite(GuiGraphicsExtractor g, GuiId sprite, int x, int y, int w, int h) {
    g.blitSprite(GuiPipeline.TEXTURED, id(sprite), x, y, w, h);
  }

  static void item(GuiGraphicsExtractor g, ItemStack stack, int x, int y) {
    g.item(stack, x, y);
  }

  static void itemDecorations(GuiGraphicsExtractor g, Font font, ItemStack stack, int x, int y) {
    g.itemDecorations(font, stack, x, y);
  }

  static void tooltip(GuiGraphicsExtractor g, Font font, List<Component> lines, int x, int y) {
    g.setTooltipForNextFrame(font, lines, Optional.empty(), x, y);
  }

  static void push(GuiGraphicsExtractor g) {
    g.pose().pushMatrix();
  }

  static void pop(GuiGraphicsExtractor g) {
    g.pose().popMatrix();
  }

  static void translate(GuiGraphicsExtractor g, float x, float y) {
    g.pose().translate(x, y);
  }

  static void scale(GuiGraphicsExtractor g, float x, float y) {
    g.pose().scale(x, y);
  }

  static void rotate(GuiGraphicsExtractor g, float radians) {
    g.pose().rotate(radians);
  }

  static void beginLayer(GuiGraphicsExtractor g) {
    g.nextStratum();
  }

  static void endLayer(GuiGraphicsExtractor g) {}

  static net.minecraft.client.gui.screens.Screen screen() {
    return Minecraft.getInstance().gui.screen();
  }

  static void setScreen(net.minecraft.client.gui.screens.Screen screen) {
    Minecraft.getInstance().gui.setScreen(screen);
  }

  static boolean hudHidden() {
    return Minecraft.getInstance().gui.hud.isHidden();
  }

  static EditBox newEditBox(Font font, int x, int y, int w, int h, Component narration) {
    return new FilteredEditBox(font, x, y, w, h, narration);
  }

  static void setFilter(EditBox box, Predicate<String> filter) {
    ((FilteredEditBox) box).filter = filter;
  }

  static void setVisible(AbstractWidget widget, boolean visible) {
    widget.setVisible(visible);
  }

  static Style withFont(Style style, GuiId font) {
    return style.withFont(new FontDescription.Resource(id(font)));
  }

  static void playSound(GuiId sound, float volume, float pitch) {
    Minecraft.getInstance()
        .getSoundManager()
        .play(
            SimpleSoundInstance.forUI(
                Holder.direct(SoundEvent.createVariableRangeEvent(id(sound))), pitch, volume));
  }
}
