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
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;

/**
 * Backend for Yarn mapped Minecraft with the {@code DrawContext} render API. Used by Fabric on
 * the versions listed in the build files.
 */
public final class YarnBackend implements GuiBackend {
  private final String loader;
  private final Set<GuiFeature> features = EnumSet.noneOf(GuiFeature.class);

  public YarnBackend(String loader) {
    this.loader = loader;
    YarnCompat.addFeatures(features);
  }

  @Override
  public String name() {
    return "yarn-" + minecraftVersion();
  }

  @Override
  public String minecraftVersion() {
    return YarnCompat.minecraftVersion();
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
    MinecraftClient mc = MinecraftClient.getInstance();
    mc.execute(() -> mc.setScreen(new HostScreen(this, controller)));
  }

  @Override
  public Object createNativeScreen(ScreenController controller) {
    return new HostScreen(this, controller);
  }

  @Override
  public void closeCurrent() {
    MinecraftClient mc = MinecraftClient.getInstance();
    mc.execute(
        () -> {
          if (mc.currentScreen instanceof HostScreen) {
            mc.currentScreen.close();
          }
        });
  }

  @Override
  public Object currentNativeScreen() {
    return MinecraftClient.getInstance().currentScreen;
  }

  @Override
  public ScreenController currentController() {
    Object s = MinecraftClient.getInstance().currentScreen;
    return s instanceof HostScreen ? ((HostScreen) s).controller() : null;
  }

  // ------------------------------------------------------------ widgets

  @Override
  public NativeWidget createButton(
      GuiText message, int x, int y, int width, int height, Runnable onPress) {
    ButtonWidget b =
        ButtonWidget.builder(toText(message), btn -> onPress.run())
            .dimensions(x, y, width, height)
            .build();
    return new YarnWidget(this, b);
  }

  @Override
  public NativeTextField createTextField(GuiText narration, int x, int y, int width, int height) {
    TextFieldWidget box =
        new TextFieldWidget(
            MinecraftClient.getInstance().textRenderer, x, y, width, height, toText(narration));
    return new YarnTextField(this, box);
  }

  @Override
  public NativeWidget wrap(Object nativeWidget) {
    return new YarnWidget(this, (ClickableWidget) nativeWidget);
  }

  // ------------------------------------------------------------ window state

  @Override
  public int guiWidth() {
    return MinecraftClient.getInstance().getWindow().getScaledWidth();
  }

  @Override
  public int guiHeight() {
    return MinecraftClient.getInstance().getWindow().getScaledHeight();
  }

  @Override
  public double guiScale() {
    return MinecraftClient.getInstance().getWindow().getScaleFactor();
  }

  @Override
  public boolean isHudHidden() {
    return MinecraftClient.getInstance().options.hudHidden;
  }

  @Override
  public boolean isDebugOverlayOpen() {
    return YarnCompat.debugOpen();
  }

  @Override
  public boolean isScreenOpen() {
    return MinecraftClient.getInstance().currentScreen != null;
  }

  // ------------------------------------------------------------ text

  @Override
  public Object toNativeText(GuiText text) {
    return toText(text);
  }

  /** Converts API text to a native {@code Text}. */
  public Text toText(GuiText t) {
    if (t == null) {
      return Text.empty();
    }
    MutableText c;
    switch (t.kind()) {
      case TRANSLATABLE:
        Object[] raw = t.args();
        Object[] args = new Object[raw.length];
        for (int i = 0; i < raw.length; i++) {
          args[i] = raw[i] instanceof GuiText ? toText((GuiText) raw[i]) : raw[i];
        }
        c = Text.translatable(t.value(), args);
        break;
      case NATIVE:
        c = ((Text) t.nativeValue()).copy();
        break;
      default:
        c = Text.literal(t.value());
    }
    if (t.hasStyle()) {
      Style s = c.getStyle();
      if (t.color() >= 0) {
        s = s.withColor(t.color());
      }
      if (t.isBold()) {
        s = s.withBold(true);
      }
      if (t.isItalic()) {
        s = s.withItalic(true);
      }
      if (t.isUnderlined()) {
        s = s.withUnderline(true);
      }
      if (t.isStrikethrough()) {
        s = s.withStrikethrough(true);
      }
      if (t.font() != null) {
        s = YarnCompat.withFont(s, t.font());
      }
      if (t.isObfuscated()) {
        s = s.withObfuscated(true);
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
    return MinecraftClient.getInstance().textRenderer.getWidth(toText(text));
  }

  @Override
  public int lineHeight() {
    return MinecraftClient.getInstance().textRenderer.fontHeight;
  }

  // ------------------------------------------------------------ HUD

  /** Called by the loader hook after vanilla draws the HUD. */
  public void renderHud(DrawContext context, float partialTick) {
    Hud.render(new YarnRenderer(this, context), this, partialTick);
  }

  @Override
  public Object connection() {
    return MinecraftClient.getInstance().getNetworkHandler();
  }

  @Override
  public boolean isPaused() {
    return MinecraftClient.getInstance().isPaused();
  }

  @Override
  public String plainText(GuiText text) {
    return toText(text).getString();
  }

  @Override
  public void playSound(GuiId id, float volume, float pitch) {
    YarnCompat.playSound(id, volume, pitch);
  }
}
