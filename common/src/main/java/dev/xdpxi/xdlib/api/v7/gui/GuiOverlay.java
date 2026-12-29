package dev.xdpxi.xdlib.api.v7.gui;

import java.util.Objects;
import java.util.function.BooleanSupplier;

/**
 * A HUD element. Register it with {@link Hud#register}. The manager draws it every frame, in order
 * of layer then priority, at its anchor, offset and scale.
 *
 * <p>Create overlays with {@link Hud#overlay(String)} or the shortcuts {@link Hud#text}, {@link
 * Hud#texture} and {@link Hud#indicator}.
 */
public final class GuiOverlay {
  /** Draw callback of an overlay. Draw at (0,0): the manager moves the origin to the anchor. */
  @FunctionalInterface
  public interface Renderer {
    void render(GuiRenderer renderer, OverlayContext context);
  }

  private final String id;
  private OverlayLayer layer = OverlayLayer.DEFAULT;
  private int priority;
  private boolean enabled = true;
  private boolean visible = true;
  private BooleanSupplier visibleWhen;
  private OverlayAnchor anchor = OverlayAnchor.TOP_LEFT;
  private int offsetX;
  private int offsetY;
  private float scale = 1f;
  private int width;
  private int height;
  private boolean hideWithHud = true;
  private boolean hideWithScreen;
  private boolean hideWithDebug;
  private Renderer renderer;
  private Runnable onRegister;
  private Runnable onUnregister;
  long order;

  GuiOverlay(String id) {
    this.id = Objects.requireNonNull(id, "id");
  }

  public String id() {
    return id;
  }

  public OverlayLayer layer() {
    return layer;
  }

  public void setLayer(OverlayLayer layer) {
    this.layer = Objects.requireNonNull(layer);
  }

  public int priority() {
    return priority;
  }

  /** Higher priority draws later (on top) within the same layer. */
  public void setPriority(int priority) {
    this.priority = priority;
  }

  public boolean isEnabled() {
    return enabled;
  }

  /** A disabled overlay stays registered but never draws and never runs its condition. */
  public void setEnabled(boolean enabled) {
    this.enabled = enabled;
  }

  public void enable() {
    enabled = true;
  }

  public void disable() {
    enabled = false;
  }

  public boolean isVisible() {
    return visible;
  }

  public void setVisible(boolean visible) {
    this.visible = visible;
  }

  public void setVisibleWhen(BooleanSupplier condition) {
    this.visibleWhen = condition;
  }

  public OverlayAnchor anchor() {
    return anchor;
  }

  public void setAnchor(OverlayAnchor anchor) {
    this.anchor = Objects.requireNonNull(anchor);
  }

  public int offsetX() {
    return offsetX;
  }

  public int offsetY() {
    return offsetY;
  }

  public void setOffset(int x, int y) {
    this.offsetX = x;
    this.offsetY = y;
  }

  public float scale() {
    return scale;
  }

  /** Scale around the anchor. Must be above 0. */
  public void setScale(float scale) {
    if (!(scale > 0f)) {
      throw new IllegalArgumentException("scale must be > 0");
    }
    this.scale = scale;
  }

  public int width() {
    return width;
  }

  public int height() {
    return height;
  }

  /** Size used to place the overlay at its anchor, before scale. Renderers may update it. */
  public void setSize(int width, int height) {
    this.width = Math.max(0, width);
    this.height = Math.max(0, height);
  }

  public void setHideWithHud(boolean hide) {
    this.hideWithHud = hide;
  }

  public void setHideWithScreen(boolean hide) {
    this.hideWithScreen = hide;
  }

  public void setHideWithDebug(boolean hide) {
    this.hideWithDebug = hide;
  }

  public void setRenderer(Renderer renderer) {
    this.renderer = renderer;
  }

  boolean shouldRender(boolean hudHidden, boolean screenOpen, boolean debugOpen) {
    if (!enabled || !visible || renderer == null) {
      return false;
    }
    if ((hudHidden && hideWithHud)
        || (screenOpen && hideWithScreen)
        || (debugOpen && hideWithDebug)) {
      return false;
    }
    return visibleWhen == null || visibleWhen.getAsBoolean();
  }

  void draw(GuiRenderer r, OverlayContext ctx) {
    float s = scale;
    int x = anchor.x(ctx.screenWidth(), Math.round(width * s)) + offsetX;
    int y = anchor.y(ctx.screenHeight(), Math.round(height * s)) + offsetY;
    r.push();
    r.translate(x, y);
    if (s != 1f) {
      r.scale(s, s);
    }
    try {
      renderer.render(r, ctx);
    } finally {
      r.pop();
    }
  }

  void fireRegister() {
    if (onRegister != null) {
      onRegister.run();
    }
  }

  void fireUnregister() {
    if (onUnregister != null) {
      onUnregister.run();
    }
  }

  /** Builder for overlays. */
  public static final class Builder {
    private final GuiOverlay overlay;

    Builder(String id) {
      overlay = new GuiOverlay(id);
    }

    public Builder layer(OverlayLayer layer) {
      overlay.setLayer(layer);
      return this;
    }

    public Builder priority(int priority) {
      overlay.setPriority(priority);
      return this;
    }

    public Builder anchor(OverlayAnchor anchor) {
      overlay.setAnchor(anchor);
      return this;
    }

    public Builder offset(int x, int y) {
      overlay.setOffset(x, y);
      return this;
    }

    public Builder scale(float scale) {
      overlay.setScale(scale);
      return this;
    }

    public Builder size(int width, int height) {
      overlay.setSize(width, height);
      return this;
    }

    public Builder visibleWhen(BooleanSupplier condition) {
      overlay.setVisibleWhen(condition);
      return this;
    }

    public Builder enabled(boolean enabled) {
      overlay.setEnabled(enabled);
      return this;
    }

    /** Whether F1 (hide HUD) hides the overlay. Default true. */
    public Builder hideWithHud(boolean hide) {
      overlay.setHideWithHud(hide);
      return this;
    }

    /** Whether an open screen hides the overlay. Default false. */
    public Builder hideWithScreen(boolean hide) {
      overlay.setHideWithScreen(hide);
      return this;
    }

    /** Whether the F3 overlay hides it. Default false. */
    public Builder hideWithDebug(boolean hide) {
      overlay.setHideWithDebug(hide);
      return this;
    }

    public Builder render(Renderer renderer) {
      overlay.setRenderer(renderer);
      return this;
    }

    /** Runs when the overlay is registered. */
    public Builder onRegister(Runnable callback) {
      overlay.onRegister = callback;
      return this;
    }

    /** Runs when the overlay is unregistered. */
    public Builder onUnregister(Runnable callback) {
      overlay.onUnregister = callback;
      return this;
    }

    public GuiOverlay build() {
      return overlay;
    }

    /** Builds and registers in one call. */
    public GuiOverlay register() {
      return Hud.register(overlay);
    }
  }
}
