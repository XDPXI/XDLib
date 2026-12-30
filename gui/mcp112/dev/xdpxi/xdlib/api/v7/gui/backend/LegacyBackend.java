package dev.xdpxi.xdlib.api.v7.gui.backend;

import net.minecraft.util.SoundEvent;
import net.minecraft.util.ResourceLocation;
import net.minecraft.client.audio.PositionedSoundRecord;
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
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.Style;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;

/**
 * Backend for Minecraft 1.12.2 (LWJGL 2, {@code GuiScreen}, immediate mode drawing). Used by Forge
 * on that version. Minecraft 1.12.2 has no text colors beyond the 16 chat colors, so a GuiText
 * color is rounded to the nearest of them.
 */
public final class LegacyBackend implements GuiBackend {
  private final String loader;
  private final Set<GuiFeature> features = EnumSet.noneOf(GuiFeature.class);

  public LegacyBackend(String loader) {
    this.loader = loader;
    features.add(GuiFeature.NATIVE_TOOLTIPS);
    features.add(GuiFeature.TEXT_FIELD_HINT);
    features.add(GuiFeature.PLAYER_PREVIEW);
  }

  @Override
  public String name() {
    return "mcp-" + minecraftVersion();
  }

  @Override
  public String minecraftVersion() {
    return "1.12.2";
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
    Minecraft mc = Minecraft.getMinecraft();
    mc.addScheduledTask(() -> mc.displayGuiScreen(new HostScreen(this, controller)));
  }

  @Override
  public Object createNativeScreen(ScreenController controller) {
    return new HostScreen(this, controller);
  }

  @Override
  public void closeCurrent() {
    Minecraft mc = Minecraft.getMinecraft();
    mc.addScheduledTask(
        () -> {
          if (mc.currentScreen instanceof HostScreen) {
            ((HostScreen) mc.currentScreen).close();
          }
        });
  }

  @Override
  public Object currentNativeScreen() {
    return Minecraft.getMinecraft().currentScreen;
  }

  @Override
  public ScreenController currentController() {
    Object s = Minecraft.getMinecraft().currentScreen;
    return s instanceof HostScreen ? ((HostScreen) s).controller() : null;
  }

  // ------------------------------------------------------------ widgets

  @Override
  public NativeWidget createButton(
      GuiText message, int x, int y, int width, int height, Runnable onPress) {
    GuiButton button = new GuiButton(0, x, y, width, height, toText(message).getFormattedText());
    return new LegacyButton(this, button, onPress);
  }

  @Override
  public NativeTextField createTextField(GuiText narration, int x, int y, int width, int height) {
    GuiTextField box =
        new GuiTextField(0, Minecraft.getMinecraft().fontRenderer, x, y, width, height);
    return new LegacyTextField(this, box);
  }

  @Override
  public NativeWidget wrap(Object nativeWidget) {
    if (nativeWidget instanceof GuiButton) {
      return new LegacyButton(this, (GuiButton) nativeWidget, null);
    }
    if (nativeWidget instanceof GuiTextField) {
      return new LegacyTextField(this, (GuiTextField) nativeWidget);
    }
    throw new IllegalArgumentException(
        "Minecraft 1.12.2 can wrap a GuiButton or a GuiTextField, not " + nativeWidget);
  }

  // ------------------------------------------------------------ window state

  private static ScaledResolution scaled() {
    return new ScaledResolution(Minecraft.getMinecraft());
  }

  @Override
  public int guiWidth() {
    return scaled().getScaledWidth();
  }

  @Override
  public int guiHeight() {
    return scaled().getScaledHeight();
  }

  @Override
  public double guiScale() {
    return scaled().getScaleFactor();
  }

  @Override
  public boolean isHudHidden() {
    return Minecraft.getMinecraft().gameSettings.hideGUI;
  }

  @Override
  public boolean isDebugOverlayOpen() {
    return Minecraft.getMinecraft().gameSettings.showDebugInfo;
  }

  @Override
  public boolean isScreenOpen() {
    return Minecraft.getMinecraft().currentScreen != null;
  }

  // ------------------------------------------------------------ text

  @Override
  public Object toNativeText(GuiText text) {
    return toText(text);
  }

  /** Converts API text to a native {@code ITextComponent}. */
  public ITextComponent toText(GuiText t) {
    if (t == null) {
      return new TextComponentString("");
    }
    ITextComponent c;
    switch (t.kind()) {
      case TRANSLATABLE:
        Object[] raw = t.args();
        Object[] args = new Object[raw.length];
        for (int i = 0; i < raw.length; i++) {
          args[i] = raw[i] instanceof GuiText ? toText((GuiText) raw[i]) : raw[i];
        }
        c = new TextComponentTranslation(t.value(), args);
        break;
      case NATIVE:
        c = ((ITextComponent) t.nativeValue()).createCopy();
        break;
      default:
        c = new TextComponentString(t.value());
    }
    if (t.hasStyle()) {
      Style s = c.getStyle();
      if (t.color() >= 0) {
        s.setColor(nearestColor(t.color()));
      }
      if (t.isBold()) {
        s.setBold(true);
      }
      if (t.isItalic()) {
        s.setItalic(true);
      }
      if (t.isUnderlined()) {
        s.setUnderlined(true);
      }
      if (t.isStrikethrough()) {
        s.setStrikethrough(true);
      }
      if (t.isObfuscated()) {
        s.setObfuscated(true);
      }
    }
    for (GuiText sib : t.siblings()) {
      c.appendSibling(toText(sib));
    }
    return c;
  }

  /** The 16 chat colors as RGB, in the order of {@link TextFormatting#values()}. */
  private static final int[] CHAT_RGB = {
    0x000000, 0x0000AA, 0x00AA00, 0x00AAAA, 0xAA0000, 0xAA00AA, 0xFFAA00, 0xAAAAAA,
    0x555555, 0x5555FF, 0x55FF55, 0x55FFFF, 0xFF5555, 0xFF55FF, 0xFFFF55, 0xFFFFFF
  };

  private static TextFormatting nearestColor(int rgb) {
    int best = 15;
    long bestDistance = Long.MAX_VALUE;
    for (int i = 0; i < CHAT_RGB.length; i++) {
      long dr = ((rgb >> 16) & 0xFF) - ((CHAT_RGB[i] >> 16) & 0xFF);
      long dg = ((rgb >> 8) & 0xFF) - ((CHAT_RGB[i] >> 8) & 0xFF);
      long db = (rgb & 0xFF) - (CHAT_RGB[i] & 0xFF);
      long distance = dr * dr + dg * dg + db * db;
      if (distance < bestDistance) {
        bestDistance = distance;
        best = i;
      }
    }
    return TextFormatting.fromColorIndex(best);
  }

  @Override
  public int textWidth(GuiText text) {
    return Minecraft.getMinecraft().fontRenderer.getStringWidth(toText(text).getFormattedText());
  }

  @Override
  public int lineHeight() {
    return Minecraft.getMinecraft().fontRenderer.FONT_HEIGHT;
  }

  // ------------------------------------------------------------ HUD

  /** Called by the loader hook after vanilla draws the HUD. */
  public void renderHud(float partialTick) {
    Hud.render(new LegacyRenderer(this), this, partialTick);
  }

  @Override
  public Object connection() {
    return Minecraft.getMinecraft().getConnection();
  }

  @Override
  public boolean isPaused() {
    return Minecraft.getMinecraft().isGamePaused();
  }

  @Override
  public String plainText(GuiText text) {
    return toText(text).getUnformattedText();
  }

  @Override
  public void playSound(GuiId id, float volume, float pitch) {
    Minecraft.getMinecraft()
        .getSoundHandler()
        .playSound(
            PositionedSoundRecord.getRecord(
                new SoundEvent(new ResourceLocation(id.namespace(), id.path())), pitch, volume));
  }
}
