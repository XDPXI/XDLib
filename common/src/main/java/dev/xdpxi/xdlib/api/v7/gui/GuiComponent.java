package dev.xdpxi.xdlib.api.v7.gui;

import dev.xdpxi.xdlib.api.v7.gui.spi.GuiBackend;
import dev.xdpxi.xdlib.api.v7.gui.spi.NativeScreen;
import dev.xdpxi.xdlib.api.v7.gui.spi.NativeWidget;
import java.util.function.BooleanSupplier;

/**
 * Base class of everything on a {@link GuiScreen}. A component owns a rectangle (relative to its
 * parent container), visibility, an active flag and an optional tooltip.
 *
 * <p>Components that map to a vanilla widget (button, text field) create the native widget when the
 * screen builds. Read it with {@link #nativeWidget()} and customise it with {@link
 * #onNativeCreated}. Other components draw themselves with the native font and textures.
 */
public abstract class GuiComponent {
  private String id = "";
  int x;
  int y;
  int width;
  int height;
  boolean visible = true;
  boolean active = true;
  BooleanSupplier visibleWhen;
  GuiText tooltip;
  private GuiContainer parent;
  private GuiScreen screen;
  private NativeWidget nativeWidget;
  java.util.function.Consumer<Object> nativeCallback;

  // ------------------------------------------------------------ identity

  public String id() {
    return id;
  }

  public void setId(String id) {
    this.id = id == null ? "" : id;
  }

  /** The container holding this component, or {@code null} when it sits directly on the screen. */
  public GuiContainer parent() {
    return parent;
  }

  /** The screen this component belongs to, or {@code null} while detached. */
  public GuiScreen screen() {
    return screen;
  }

  // ------------------------------------------------------------ geometry

  /** X relative to the parent container (or the screen). */
  public int x() {
    return x;
  }

  /** Y relative to the parent container (or the screen). */
  public int y() {
    return y;
  }

  public int width() {
    return width;
  }

  public int height() {
    return height;
  }

  /** X on the screen. */
  public int absX() {
    return parent == null ? x : parent.childOriginX() + x;
  }

  /** Y on the screen. */
  public int absY() {
    return parent == null ? y : parent.childOriginY() + y;
  }

  public void setPosition(int x, int y) {
    this.x = x;
    this.y = y;
    sync();
  }

  public void setSize(int width, int height) {
    this.width = Math.max(0, width);
    this.height = Math.max(0, height);
    sync();
  }

  public void setBounds(int x, int y, int width, int height) {
    this.x = x;
    this.y = y;
    this.width = Math.max(0, width);
    this.height = Math.max(0, height);
    sync();
  }

  /** Whether the point (screen coordinates) lies inside this component. */
  public boolean contains(double px, double py) {
    int ax = absX();
    int ay = absY();
    return px >= ax && px < ax + width && py >= ay && py < ay + height;
  }

  // ------------------------------------------------------------ state

  public boolean isVisible() {
    return visible;
  }

  public void setVisible(boolean visible) {
    this.visible = visible;
    sync();
  }

  public void show() {
    setVisible(true);
  }

  public void hide() {
    setVisible(false);
  }

  /** Shows the component only while the condition is true. Pass {@code null} to remove it. */
  public void setVisibleWhen(BooleanSupplier condition) {
    this.visibleWhen = condition;
    sync();
  }

  /** True when this component and all its parents are shown and their conditions hold. */
  public boolean isEffectivelyVisible() {
    if (!visible || (visibleWhen != null && !visibleWhen.getAsBoolean())) {
      return false;
    }
    return parent == null || (parent.isEffectivelyVisible() && parent.isChildShown(this));
  }

  public boolean isActive() {
    return active;
  }

  public void setActive(boolean active) {
    this.active = active;
    sync();
  }

  public void enable() {
    setActive(true);
  }

  public void disable() {
    setActive(false);
  }

  /** Whether this component and its parents accept input. */
  public boolean isEffectivelyActive() {
    return active && (parent == null || parent.isEffectivelyActive());
  }

  public GuiText tooltip() {
    return tooltip;
  }

  /** Sets the hover tooltip. {@code null} removes it. */
  public void setTooltip(GuiText tooltip) {
    this.tooltip = tooltip;
    sync();
  }

  // ------------------------------------------------------------ native access

  /** The native widget, or {@code null} when none exists (not built yet, or a drawn component). */
  public NativeWidget nativeWidget() {
    return nativeWidget;
  }

  /** The native widget object ({@code AbstractWidget}), cast to the type you expect. */
  @SuppressWarnings("unchecked")
  public <T> T nativeHandle() {
    return nativeWidget == null ? null : (T) nativeWidget.handle();
  }

  /**
   * Runs the callback every time the native widget is created, with the widget object. Use it to
   * call vanilla methods the API does not wrap. The callback runs again after a resize rebuilds the
   * widget.
   */
  public void onNativeCreated(java.util.function.Consumer<Object> callback) {
    this.nativeCallback = callback;
    if (nativeWidget != null && callback != null) {
      callback.accept(nativeWidget.handle());
    }
  }

  /** Creates the native widget for this component, or returns {@code null}. */
  protected NativeWidget createNative(GuiBackend backend) {
    return null;
  }

  // ------------------------------------------------------------ lifecycle

  void attach(GuiScreen screen, GuiContainer parent) {
    this.screen = screen;
    this.parent = parent;
  }

  void detach() {
    releaseNative(null);
    this.screen = null;
    this.parent = null;
  }

  /** Called by the screen when native widgets are (re)built. */
  void buildNative(GuiBackend backend, NativeScreen host) {
    releaseNative(null);
    NativeWidget created = createNative(backend);
    if (created != null) {
      nativeWidget = created;
      host.addWidget(created);
      sync();
      if (nativeCallback != null) {
        nativeCallback.accept(created.handle());
      }
    }
  }

  void releaseNative(NativeScreen host) {
    if (nativeWidget != null) {
      if (host != null) {
        host.removeWidget(nativeWidget);
      }
      nativeWidget = null;
    }
  }

  /** Pushes position, visibility and activity to the native widget. */
  public void sync() {
    if (nativeWidget == null) {
      return;
    }
    nativeWidget.setBounds(absX(), absY(), width, height);
    nativeWidget.setVisible(isEffectivelyVisible());
    nativeWidget.setActive(isEffectivelyActive());
    if (screen != null && screen.supportsNativeTooltips()) {
      nativeWidget.setTooltip(tooltip);
    }
    onSync(nativeWidget);
  }

  /** Hook for subclasses to push their own state to the native widget. */
  protected void onSync(NativeWidget widget) {}

  // ------------------------------------------------------------ events

  /** Called every client tick while the screen is open. */
  protected void tick() {}

  /** Draws the component. Native widgets are drawn by Minecraft, so they leave this empty. */
  protected void render(GuiRenderer renderer, int mouseX, int mouseY, float partialTick) {}

  protected boolean mouseClicked(double x, double y, int button) {
    return false;
  }

  protected boolean mouseReleased(double x, double y, int button) {
    return false;
  }

  protected boolean mouseDragged(double x, double y, int button, double dx, double dy) {
    return false;
  }

  protected boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
    return false;
  }

  protected boolean keyPressed(int key, int scancode, int modifiers) {
    return false;
  }

  protected boolean keyReleased(int key, int scancode, int modifiers) {
    return false;
  }

  protected boolean charTyped(int codePoint, int modifiers) {
    return false;
  }

  // ------------------------------------------------------------ builders

  /**
   * Common builder methods. Concrete components extend it, so {@code Gui.button().position(1,2)}
   * keeps the button type.
   */
  public abstract static class Builder<B extends Builder<B, T>, T extends GuiComponent> {
    protected final T component;

    protected Builder(T component) {
      this.component = component;
    }

    protected abstract B self();

    public B id(String id) {
      component.setId(id);
      return self();
    }

    public B position(int x, int y) {
      component.x = x;
      component.y = y;
      return self();
    }

    public B size(int width, int height) {
      component.width = Math.max(0, width);
      component.height = Math.max(0, height);
      return self();
    }

    public B bounds(int x, int y, int width, int height) {
      position(x, y);
      return size(width, height);
    }

    public B visible(boolean visible) {
      component.visible = visible;
      return self();
    }

    public B active(boolean active) {
      component.active = active;
      return self();
    }

    public B visibleWhen(BooleanSupplier condition) {
      component.visibleWhen = condition;
      return self();
    }

    public B tooltip(GuiText tooltip) {
      component.tooltip = tooltip;
      return self();
    }

    public B tooltip(String tooltip) {
      return tooltip(GuiText.literal(tooltip));
    }

    /** Runs the callback with the native widget each time it is created. */
    public B onNativeCreated(java.util.function.Consumer<Object> callback) {
      component.nativeCallback = callback;
      return self();
    }

    public T build() {
      return component;
    }
  }
}
