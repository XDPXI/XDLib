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
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

/**
 * Backend for Mojang mapped Minecraft 1.20.4 to 1.21.1 ({@code GuiGraphicsExtractor} render API). Used by
 * NeoForge on those versions.
 */
public final class MojmapBackend implements GuiBackend {
  private final String loader;
  private final Set<GuiFeature> features = EnumSet.noneOf(GuiFeature.class);

  public MojmapBackend(String loader) {
    this.loader = loader;
    features.add(GuiFeature.NATIVE_TOOLTIPS);
    features.add(GuiFeature.SPRITE_ATLAS);
    features.add(GuiFeature.TEXT_FIELD_HINT);
    features.add(GuiFeature.PLAYER_PREVIEW);
    if (MojCompat.hasBlur()) {
      features.add(GuiFeature.BLUR_BACKGROUND);
    }
  }

  @Override
  public String name() {
    return "mojmap-" + minecraftVersion();
  }

  @Override
  public String minecraftVersion() {
    return MojCompat.minecraftVersion();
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
    mc.execute(() -> MojCompat.setScreen(new HostScreen(this, controller)));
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
          if (MojCompat.screen() instanceof HostScreen) {
            MojCompat.screen().onClose();
          }
        });
  }

  @Override
  public Object currentNativeScreen() {
    return MojCompat.screen();
  }

  @Override
  public ScreenController currentController() {
    Object s = MojCompat.screen();
    return s instanceof HostScreen ? ((HostScreen) s).controller() : null;
  }

  // ------------------------------------------------------------ widgets

  @Override
  public NativeWidget createButton(
      GuiText message, int x, int y, int width, int height, Runnable onPress) {
    Button b =
        Button.builder(toComponent(message), btn -> onPress.run())
            .bounds(x, y, width, height)
            .build();
    return new MojWidget(this, b);
  }

  @Override
  public NativeTextField createTextField(GuiText narration, int x, int y, int width, int height) {
    EditBox box = MojCompat.newEditBox(Minecraft.getInstance().font, x, y, width, height, toComponent(narration));
    return new MojTextField(this, box);
  }

  @Override
  public NativeWidget wrap(Object nativeWidget) {
    return new MojWidget(this, (AbstractWidget) nativeWidget);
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
    return MojCompat.hudHidden();
  }

  @Override
  public boolean isDebugOverlayOpen() {
    return Minecraft.getInstance().getDebugOverlay().showDebugScreen();
  }

  @Override
  public boolean isScreenOpen() {
    return MojCompat.screen() != null;
  }

  // ------------------------------------------------------------ text

  @Override
  public Object toNativeText(GuiText text) {
    return toComponent(text);
  }

  /** Converts API text to a native {@code Component}. */
  public Component toComponent(GuiText t) {
    if (t == null) {
      return Component.empty();
    }
    MutableComponent c;
    switch (t.kind()) {
      case TRANSLATABLE:
        Object[] raw = t.args();
        Object[] args = new Object[raw.length];
        for (int i = 0; i < raw.length; i++) {
          args[i] = raw[i] instanceof GuiText ? toComponent((GuiText) raw[i]) : raw[i];
        }
        c = Component.translatable(t.value(), args);
        break;
      case NATIVE:
        c = ((Component) t.nativeValue()).copy();
        break;
      default:
        c = Component.literal(t.value());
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
        s = s.withUnderlined(true);
      }
      if (t.isStrikethrough()) {
        s = s.withStrikethrough(true);
      }
      if (t.font() != null) {
        s = MojCompat.withFont(s, t.font());
      }
      if (t.isObfuscated()) {
        s = s.withObfuscated(true);
      }
      c.setStyle(s);
    }
    for (GuiText sib : t.siblings()) {
      c.append(toComponent(sib));
    }
    return c;
  }

  @Override
  public int textWidth(GuiText text) {
    return Minecraft.getInstance().font.width(toComponent(text));
  }

  @Override
  public int lineHeight() {
    return Minecraft.getInstance().font.lineHeight;
  }

  // ------------------------------------------------------------ HUD

  /** Called by the loader hook after vanilla draws the HUD. */
  public void renderHud(GuiGraphicsExtractor graphics, float partialTick) {
    Hud.render(new MojRenderer(this, graphics), this, partialTick);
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
    return toComponent(text).getString();
  }

  @Override
  public void playSound(GuiId id, float volume, float pitch) {
    MojCompat.playSound(id, volume, pitch);
  }
}
