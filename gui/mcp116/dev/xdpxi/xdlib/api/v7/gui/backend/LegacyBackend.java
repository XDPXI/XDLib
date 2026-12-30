package dev.xdpxi.xdlib.api.v7.gui.backend;

import dev.xdpxi.xdlib.api.v7.gui.GuiId;
import dev.xdpxi.xdlib.api.v7.gui.GuiFeature;
import dev.xdpxi.xdlib.api.v7.gui.GuiText;
import dev.xdpxi.xdlib.api.v7.gui.Hud;
import dev.xdpxi.xdlib.api.v7.gui.spi.GuiBackend;
import dev.xdpxi.xdlib.api.v7.gui.spi.NativeTextField;
import dev.xdpxi.xdlib.api.v7.gui.spi.NativeWidget;
import dev.xdpxi.xdlib.api.v7.gui.spi.ScreenController;
import java.util.EnumSet;
import java.util.Set;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.gui.widget.Widget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.util.text.IFormattableTextComponent;
import net.minecraft.util.text.Style;
import net.minecraft.util.text.ITextComponent;

/**
 * Backend for MCP class named (Forge 1.16.5) Minecraft 1.19.x ({@code MatrixStack} render API, no {@code
 * DrawContext}). Used by Fabric on those versions.
 */
public final class LegacyBackend implements GuiBackend {
  private final String loader;
  private final Set<GuiFeature> features = EnumSet.noneOf(GuiFeature.class);

  public LegacyBackend(String loader) {
    this.loader = loader;
    LegacyCompat.addFeatures(features);
  }

  @Override
  public String name() {
    return "mojmap-" + minecraftVersion();
  }

  @Override
  public String minecraftVersion() {
    return LegacyCompat.minecraftVersion();
  }

  @Override
  public String loader() {
    return loader;
  }

  @Override
  public Set<GuiFeature> features() {
    return features;
  }

  // ------------------------------------------------------------ screens

  @Override
  public void open(ScreenController controller) {
    Minecraft mc = Minecraft.getInstance();
    mc.execute(() -> mc.setScreen(new HostScreen(this, controller)));
  }

  @Override
  public Object createNativeScreen(ScreenController controller) {
    return new HostScreen(this, controller);
  }

  @Override
  public void closeCurrent() {
    Minecraft mc = Minecraft.getInstance();
    mc.execute(
        () -> {
          if (mc.screen instanceof HostScreen) {
            mc.screen.onClose();
          }
        });
  }

  @Override
  public Object currentNativeScreen() {
    return Minecraft.getInstance().screen;
  }

  @Override
  public ScreenController currentController() {
    Object s = Minecraft.getInstance().screen;
    return s instanceof HostScreen ? ((HostScreen) s).controller() : null;
  }

  // ------------------------------------------------------------ widgets

  @Override
  public NativeWidget createButton(
      GuiText message, int x, int y, int width, int height, Runnable onPress) {
    return new LegacyWidget(this, LegacyCompat.button(toText(message), x, y, width, height, onPress));
  }

  @Override
  public NativeTextField createTextField(GuiText narration, int x, int y, int width, int height) {
    TextFieldWidget box =
        new TextFieldWidget(
            Minecraft.getInstance().font, x, y, width, height, toText(narration));
    return new LegacyTextField(this, box);
  }

  @Override
  public NativeWidget wrap(Object nativeWidget) {
    return new LegacyWidget(this, (Widget) nativeWidget);
  }

  // ------------------------------------------------------------ window state

  @Override
  public int guiWidth() {
    return Minecraft.getInstance().getWindow().getGuiScaledWidth();
  }

  @Override
  public int guiHeight() {
    return Minecraft.getInstance().getWindow().getGuiScaledHeight();
  }

  @Override
  public double guiScale() {
    return Minecraft.getInstance().getWindow().getGuiScale();
  }

  @Override
  public boolean isHudHidden() {
    return Minecraft.getInstance().options.hideGui;
  }

  @Override
  public boolean isDebugOverlayOpen() {
    return Minecraft.getInstance().options.renderDebug;
  }

  @Override
  public boolean isScreenOpen() {
    return Minecraft.getInstance().screen != null;
  }

  // ------------------------------------------------------------ text

  @Override
  public Object toNativeText(GuiText text) {
    return toText(text);
  }

  /** Converts API text to a native {@code ITextComponent}. */
  public ITextComponent toText(GuiText t) {
    if (t == null) {
      return LegacyCompat.empty();
    }
    IFormattableTextComponent c;
    switch (t.kind()) {
      case TRANSLATABLE:
        Object[] raw = t.args();
        Object[] args = new Object[raw.length];
        for (int i = 0; i < raw.length; i++) {
          args[i] = raw[i] instanceof GuiText ? toText((GuiText) raw[i]) : raw[i];
        }
        c = LegacyCompat.translatable(t.value(), args);
        break;
      case NATIVE:
        c = ((ITextComponent) t.nativeValue()).copy();
        break;
      default:
        c = LegacyCompat.literal(t.value());
    }
    if (t.hasStyle()) {
      Style s = c.getStyle();
      if (t.color() >= 0) {
        s = LegacyCompat.withColor(s, t.color());
      }
      if (t.isBold()) {
        s = s.withBold(true);
      }
      if (t.isItalic()) {
        s = s.withItalic(true);
      }
      if (t.isUnderlined()) {
        s = s.withUnderlined(true);
      }
      if (t.isStrikethrough()) {
        s = s.setStrikethrough(true);
      }
      if (t.font() != null) {
        s = LegacyCompat.withFont(s, t.font());
      }
      if (t.isObfuscated()) {
        s = s.setObfuscated(true);
      }
      c.setStyle(s);
    }
    for (GuiText sib : t.siblings()) {
      c.append(toText(sib));
    }
    return c;
  }

  @Override
  public int textWidth(GuiText text) {
    return Minecraft.getInstance().font.width(toText(text));
  }

  @Override
  public int lineHeight() {
    return Minecraft.getInstance().font.lineHeight;
  }

  // ------------------------------------------------------------ HUD

  /** Called by the loader hook after vanilla draws the HUD. */
  public void renderHud(MatrixStack matrices, float partialTick) {
    Hud.render(new LegacyRenderer(this, matrices), this, partialTick);
  }

  @Override
  public Object connection() {
    return Minecraft.getInstance().getConnection();
  }

  @Override
  public boolean isPaused() {
    return Minecraft.getInstance().isPaused();
  }

  @Override
  public String plainText(GuiText text) {
    return toText(text).getString();
  }

  @Override
  public void playSound(GuiId id, float volume, float pitch) {
    LegacyCompat.playSound(id, volume, pitch);
  }
}
