package dev.xdpxi.xdlib.api.v7.gui;

import dev.xdpxi.xdlib.api.v7.gui.spi.GuiBackend;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/**
 * Registry and renderer of HUD overlays. The loader hook of each backend calls {@link #render}
 * once per frame after vanilla draws the HUD.
 *
 * <pre>{@code
 * Hud.text("example:fps")
 *     .text(() -> GuiText.literal("Hello HUD"))
 *     .anchor(OverlayAnchor.TOP_RIGHT).offset(-4, 4)
 *     .register();
 * }</pre>
 */
public final class Hud {
  private static final Map<String, GuiOverlay> BY_ID = new ConcurrentHashMap<>();
  private static final List<GuiOverlay> ORDERED = new CopyOnWriteArrayList<>();
  private static long counter;
  private static long frame;

  private Hud() {}

  // ------------------------------------------------------------ registry

  /** Starts an overlay builder. Draw with {@link GuiOverlay.Builder#render}. */
  public static GuiOverlay.Builder overlay(String id) {
    return new GuiOverlay.Builder(id);
  }

  /**
   * Registers an overlay.
   *
   * @throws IllegalArgumentException if the id is already used
   */
  public static synchronized GuiOverlay register(GuiOverlay overlay) {
    if (BY_ID.putIfAbsent(overlay.id(), overlay) != null) {
      throw new IllegalArgumentException("Overlay already registered: " + overlay.id());
    }
    overlay.order = counter++;
    ORDERED.add(overlay);
    sort();
    overlay.fireRegister();
    return overlay;
  }

  /** Removes an overlay. Returns false when no overlay has the id. */
  public static synchronized boolean unregister(String id) {
    GuiOverlay o = BY_ID.remove(id);
    if (o == null) {
      return false;
    }
    ORDERED.remove(o);
    o.fireUnregister();
    return true;
  }

  public static GuiOverlay get(String id) {
    return BY_ID.get(id);
  }

  public static boolean isRegistered(String id) {
    return BY_ID.containsKey(id);
  }

  /** All overlays in draw order. */
  public static List<GuiOverlay> overlays() {
    return Collections.unmodifiableList(new ArrayList<>(ORDERED));
  }

  /** Enables or disables an overlay by id. Returns false when not registered. */
  public static boolean setEnabled(String id, boolean enabled) {
    GuiOverlay o = BY_ID.get(id);
    if (o == null) {
      return false;
    }
    o.setEnabled(enabled);
    return true;
  }

  /** Call after changing a layer or priority so the draw order updates. */
  public static synchronized void sort() {
    List<GuiOverlay> copy = new ArrayList<>(ORDERED);
    copy.sort(
        Comparator.comparingInt((GuiOverlay o) -> o.layer().order())
            .thenComparingInt(GuiOverlay::priority)
            .thenComparingLong(o -> o.order));
    ORDERED.clear();
    ORDERED.addAll(copy);
  }

  // ------------------------------------------------------------ rendering

  /**
   * Draws all overlays. Called by the backend hook. Overlays that throw are disabled and the error
   * is reported once, so one broken overlay cannot crash the game.
   */
  public static void render(GuiRenderer renderer, GuiBackend backend, float partialTick) {
    if (ORDERED.isEmpty()) {
      return;
    }
    boolean hudHidden = backend.isHudHidden();
    boolean screenOpen = backend.isScreenOpen();
    boolean debugOpen = backend.isDebugOverlayOpen();
    OverlayContext ctx = new OverlayContext(renderer.guiWidth(), renderer.guiHeight(), partialTick, frame++);
    for (GuiOverlay o : ORDERED) {
      try {
        if (o.shouldRender(hudHidden, screenOpen, debugOpen)) {
          o.draw(renderer, ctx);
        }
      } catch (RuntimeException e) {
        o.setEnabled(false);
        System.err.println("[XDLib] Overlay '" + o.id() + "' threw and was disabled: " + e);
        e.printStackTrace();
      }
    }
  }

  // ------------------------------------------------------------ ready made overlays

  /** A text overlay. The size follows the text, so anchors work without a size. */
  public static TextBuilder text(String id) {
    return new TextBuilder(id);
  }

  /** A texture overlay. */
  public static TextureBuilder texture(String id) {
    return new TextureBuilder(id);
  }

  /** A status indicator: coloured dot, optional item icon and text. */
  public static IndicatorBuilder indicator(String id) {
    return new IndicatorBuilder(id);
  }

  /** Builder for text overlays. */
  public static final class TextBuilder {
    private final GuiOverlay.Builder base;
    private Supplier<GuiText> text = GuiText::empty;
    private int color = GuiColor.WHITE;
    private boolean shadow = true;
    private int background;
    private int padding = 2;

    TextBuilder(String id) {
      base = new GuiOverlay.Builder(id);
    }

    public TextBuilder text(Supplier<GuiText> text) {
      this.text = text;
      return this;
    }

    public TextBuilder text(GuiText text) {
      this.text = () -> text;
      return this;
    }

    public TextBuilder color(int argb) {
      this.color = argb;
      return this;
    }

    public TextBuilder shadow(boolean shadow) {
      this.shadow = shadow;
      return this;
    }

    /** Fills a box behind the text (ARGB). 0 draws none. */
    public TextBuilder background(int argb) {
      this.background = argb;
      return this;
    }

    public TextBuilder padding(int pixels) {
      this.padding = pixels;
      return this;
    }

    public TextBuilder anchor(OverlayAnchor anchor) {
      base.anchor(anchor);
      return this;
    }

    public TextBuilder offset(int x, int y) {
      base.offset(x, y);
      return this;
    }

    public TextBuilder scale(float scale) {
      base.scale(scale);
      return this;
    }

    public TextBuilder layer(OverlayLayer layer) {
      base.layer(layer);
      return this;
    }

    public TextBuilder priority(int priority) {
      base.priority(priority);
      return this;
    }

    public TextBuilder visibleWhen(java.util.function.BooleanSupplier condition) {
      base.visibleWhen(condition);
      return this;
    }

    public GuiOverlay build() {
      GuiOverlay[] self = new GuiOverlay[1];
      base.render(
          (r, ctx) -> {
            GuiText t = text.get();
            int w = r.textWidth(t) + padding * 2;
            int h = r.lineHeight() + padding * 2;
            self[0].setSize(w, h);
            if (background != 0) {
              r.fill(0, 0, w, h, background);
            }
            r.text(t, padding, padding, color, shadow);
          });
      self[0] = base.build();
      self[0].setSize(1, 9);
      return self[0];
    }

    public GuiOverlay register() {
      return Hud.register(build());
    }
  }

  /** Builder for texture overlays. */
  public static final class TextureBuilder {
    private final GuiOverlay.Builder base;
    private GuiId texture;
    private boolean sprite;
    private int width = 16;
    private int height = 16;
    private float u;
    private float v;
    private int regionWidth;
    private int regionHeight;
    private int textureWidth = 256;
    private int textureHeight = 256;
    private int tint = GuiColor.WHITE;

    TextureBuilder(String id) {
      base = new GuiOverlay.Builder(id);
    }

    /** Whole texture file with its pixel size. */
    public TextureBuilder texture(GuiId texture, int textureWidth, int textureHeight) {
      this.texture = texture;
      this.sprite = false;
      this.textureWidth = textureWidth;
      this.textureHeight = textureHeight;
      return this;
    }

    public TextureBuilder region(float u, float v, int width, int height) {
      this.u = u;
      this.v = v;
      this.regionWidth = width;
      this.regionHeight = height;
      return this;
    }

    public TextureBuilder sprite(GuiId sprite) {
      this.texture = sprite;
      this.sprite = true;
      return this;
    }

    /** Drawn size in GUI pixels. */
    public TextureBuilder size(int width, int height) {
      this.width = width;
      this.height = height;
      return this;
    }

    public TextureBuilder tint(int argb) {
      this.tint = argb;
      return this;
    }

    public TextureBuilder anchor(OverlayAnchor anchor) {
      base.anchor(anchor);
      return this;
    }

    public TextureBuilder offset(int x, int y) {
      base.offset(x, y);
      return this;
    }

    public TextureBuilder scale(float scale) {
      base.scale(scale);
      return this;
    }

    public TextureBuilder layer(OverlayLayer layer) {
      base.layer(layer);
      return this;
    }

    public TextureBuilder priority(int priority) {
      base.priority(priority);
      return this;
    }

    public TextureBuilder visibleWhen(java.util.function.BooleanSupplier condition) {
      base.visibleWhen(condition);
      return this;
    }

    public GuiOverlay build() {
      if (texture == null) {
        throw new IllegalStateException("texture or sprite is required");
      }
      base.size(width, height);
      base.render(
          (r, ctx) -> {
            if (sprite) {
              r.sprite(texture, 0, 0, width, height);
            } else {
              r.texture(
                  texture,
                  0,
                  0,
                  width,
                  height,
                  u,
                  v,
                  regionWidth == 0 ? textureWidth : regionWidth,
                  regionHeight == 0 ? textureHeight : regionHeight,
                  textureWidth,
                  textureHeight,
                  tint);
            }
          });
      return base.build();
    }

    public GuiOverlay register() {
      return Hud.register(build());
    }
  }

  /** Builder for status indicators. */
  public static final class IndicatorBuilder {
    private final GuiOverlay.Builder base;
    private Supplier<GuiText> label = GuiText::empty;
    private IntSupplier status = () -> GuiColor.GREEN;
    private String itemId;
    private int textColor = GuiColor.WHITE;

    IndicatorBuilder(String id) {
      base = new GuiOverlay.Builder(id);
    }

    public IndicatorBuilder label(Supplier<GuiText> label) {
      this.label = label;
      return this;
    }

    public IndicatorBuilder label(GuiText label) {
      this.label = () -> label;
      return this;
    }

    /** Colour of the status dot, read every frame. */
    public IndicatorBuilder status(IntSupplier argb) {
      this.status = argb;
      return this;
    }

    /** Item icon drawn left of the text, for example {@code minecraft:clock}. */
    public IndicatorBuilder icon(String itemId) {
      this.itemId = itemId;
      return this;
    }

    public IndicatorBuilder textColor(int argb) {
      this.textColor = argb;
      return this;
    }

    public IndicatorBuilder anchor(OverlayAnchor anchor) {
      base.anchor(anchor);
      return this;
    }

    public IndicatorBuilder offset(int x, int y) {
      base.offset(x, y);
      return this;
    }

    public IndicatorBuilder layer(OverlayLayer layer) {
      base.layer(layer);
      return this;
    }

    public IndicatorBuilder visibleWhen(java.util.function.BooleanSupplier condition) {
      base.visibleWhen(condition);
      return this;
    }

    public GuiOverlay build() {
      GuiOverlay[] self = new GuiOverlay[1];
      base.render(
          (r, ctx) -> {
            GuiText t = label.get();
            int x = 0;
            r.fill(x, 3, x + 6, 9, GuiColor.BLACK);
            r.fill(x + 1, 4, x + 5, 8, status.getAsInt());
            x += 9;
            if (itemId != null) {
              r.push();
              r.translate(x, -3);
              r.item(itemId, 0, 0);
              r.pop();
              x += 18;
            }
            r.text(t, x, 1, textColor, true);
            self[0].setSize(x + r.textWidth(t), 12);
          });
      self[0] = base.build();
      self[0].setSize(40, 12);
      return self[0];
    }

    public GuiOverlay register() {
      return Hud.register(build());
    }
  }
}
