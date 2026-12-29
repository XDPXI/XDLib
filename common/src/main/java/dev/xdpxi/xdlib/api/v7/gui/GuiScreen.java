package dev.xdpxi.xdlib.api.v7.gui;

import dev.xdpxi.xdlib.api.v7.gui.spi.GuiBackend;
import dev.xdpxi.xdlib.api.v7.gui.spi.NativeScreen;
import dev.xdpxi.xdlib.api.v7.gui.spi.ScreenController;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * A screen made of {@link GuiComponent}s. The API hosts it in a real Minecraft {@code Screen}, so
 * background, narration, focus handling and widget input are vanilla. Reach the host with {@link
 * #nativeScreen()}.
 *
 * <pre>{@code
 * GuiScreen screen = Gui.createScreen().title(GuiText.literal("Example")).build();
 * screen.add(Gui.button().text("Close").position(20, 20).size(100, 20)
 *     .onClick(b -> screen.close()).build());
 * Gui.open(screen);
 * }</pre>
 */
public class GuiScreen implements ScreenController {
  /** Draw callback. */
  @FunctionalInterface
  public interface RenderHandler {
    void render(GuiScreen screen, GuiRenderer renderer, int mouseX, int mouseY, float partialTick);
  }

  /** Key callback. Return true to consume the event. */
  @FunctionalInterface
  public interface KeyHandler {
    boolean key(GuiScreen screen, int key, int scancode, int modifiers);
  }

  /** Character callback. Return true to consume the event. */
  @FunctionalInterface
  public interface CharHandler {
    boolean character(GuiScreen screen, int codePoint, int modifiers);
  }

  /** Mouse button callback. Return true to consume the event. */
  @FunctionalInterface
  public interface MouseHandler {
    boolean mouse(GuiScreen screen, double x, double y, int button);
  }

  /** Mouse drag callback. Return true to consume the event. */
  @FunctionalInterface
  public interface DragHandler {
    boolean drag(GuiScreen screen, double x, double y, int button, double dx, double dy);
  }

  /** Scroll callback. Return true to consume the event. */
  @FunctionalInterface
  public interface ScrollHandler {
    boolean scroll(GuiScreen screen, double x, double y, double horizontal, double vertical);
  }

  private final GuiText title;
  private final GuiContainer root = new GuiContainer();
  private GuiBackground background = GuiBackground.DEFAULT;
  private boolean pausesGame;
  private boolean closesOnEscape = true;
  private GuiScreen parentScreen;
  private Object nativeParentScreen;

  private NativeScreen host;
  private boolean everInitialised;
  private int width;
  private int height;
  private boolean nativeTooltips;
  private GuiComponent hoveredComponent;

  private final List<Consumer<GuiScreen>> initHandlers = new ArrayList<>();
  private final List<LayoutHandler> layoutHandlers = new ArrayList<>();
  private final List<BiConsumer<Integer, Integer>> resizeHandlers = new ArrayList<>();
  private final List<Consumer<GuiScreen>> tickHandlers = new ArrayList<>();
  private final List<Consumer<GuiScreen>> closeHandlers = new ArrayList<>();
  private final List<RenderHandler> backgroundHandlers = new ArrayList<>();
  private final List<RenderHandler> renderHandlers = new ArrayList<>();
  private final List<KeyHandler> keyPressHandlers = new ArrayList<>();
  private final List<KeyHandler> keyReleaseHandlers = new ArrayList<>();
  private final List<CharHandler> charHandlers = new ArrayList<>();
  private final List<MouseHandler> clickHandlers = new ArrayList<>();
  private final List<MouseHandler> releaseHandlers = new ArrayList<>();
  private final List<DragHandler> dragHandlers = new ArrayList<>();
  private final List<ScrollHandler> scrollHandlers = new ArrayList<>();

  /** Layout callback, run every time the native widgets are built, with the screen size. */
  @FunctionalInterface
  public interface LayoutHandler {
    void layout(GuiScreen screen, int width, int height);
  }

  GuiScreen(GuiText title) {
    this.title = title == null ? GuiText.empty() : title;
    root.attach(this, null);
  }

  // ------------------------------------------------------------ factory

  /** Starts a screen builder. Same as {@link Gui#createScreen()}. */
  public static Builder builder() {
    return new Builder();
  }

  // ------------------------------------------------------------ components

  /** Adds components to the screen. If the screen is open their native widgets appear now. */
  public GuiScreen add(GuiComponent... components) {
    root.add(components);
    return this;
  }

  public boolean remove(GuiComponent component) {
    if (component.parent() == root) {
      return root.remove(component);
    }
    return component.parent() != null && component.parent().remove(component);
  }

  /** Removes every component. */
  public GuiScreen clear() {
    root.clear();
    return this;
  }

  /** Top level components. */
  public List<GuiComponent> components() {
    return root.children();
  }

  /** Finds a component anywhere in the screen by id. */
  public GuiComponent find(String id) {
    return root.find(id);
  }

  void componentAdded(GuiComponent c) {
    if (host != null) {
      c.buildNative(Gui.backend(), host);
    }
  }

  void componentRemoving(GuiComponent c) {
    if (host != null) {
      c.releaseNative(host);
    }
  }

  boolean supportsNativeTooltips() {
    return nativeTooltips;
  }

  // ------------------------------------------------------------ properties

  @Override
  public GuiText title() {
    return title;
  }

  @Override
  public boolean pausesGame() {
    return pausesGame;
  }

  @Override
  public boolean closesOnEscape() {
    return closesOnEscape;
  }

  @Override
  public GuiBackground background() {
    return background;
  }

  public void setBackground(GuiBackground background) {
    this.background = Objects.requireNonNull(background);
  }

  public void setPausesGame(boolean pausesGame) {
    this.pausesGame = pausesGame;
  }

  public void setClosesOnEscape(boolean closesOnEscape) {
    this.closesOnEscape = closesOnEscape;
  }

  /** The screen shown again when this one closes, or {@code null}. */
  @Override
  public GuiScreen parent() {
    return parentScreen;
  }

  /** The native screen shown again when this one closes, or {@code null}. */
  @Override
  public Object nativeParent() {
    return nativeParentScreen;
  }

  /** Width of the screen in GUI pixels. 0 while closed. */
  public int width() {
    return width;
  }

  /** Height of the screen in GUI pixels. 0 while closed. */
  public int height() {
    return height;
  }

  public boolean isOpen() {
    return host != null;
  }

  /** The component the mouse hovered during the last frame, or {@code null}. */
  public GuiComponent hovered() {
    return hoveredComponent;
  }

  // ------------------------------------------------------------ open and close

  /** Opens this screen. Same as {@link Gui#open(GuiScreen)}. */
  public void open() {
    Gui.open(this);
  }

  /** Closes this screen. */
  public void close() {
    if (host != null) {
      host.close();
    }
  }

  /** Rebuilds all native widgets, like a window resize. */
  public void rebuild() {
    if (host != null) {
      host.rebuild();
    }
  }

  /**
   * The native screen hosting this one ({@code net.minecraft.client.gui.screens.Screen} or {@code
   * net.minecraft.client.gui.screen.Screen}), or {@code null} while closed.
   */
  @SuppressWarnings("unchecked")
  public <T> T nativeScreen() {
    return host == null ? null : (T) host.handle();
  }

  // ------------------------------------------------------------ events

  /** Runs once, on the first build after the screen opens. */
  public GuiScreen onInit(Consumer<GuiScreen> handler) {
    initHandlers.add(handler);
    return this;
  }

  /** Runs on every build (open and resize) so you can position components for the new size. */
  public GuiScreen onLayout(LayoutHandler handler) {
    layoutHandlers.add(handler);
    return this;
  }

  /** Runs after a resize with the new width and height. */
  public GuiScreen onResize(BiConsumer<Integer, Integer> handler) {
    resizeHandlers.add(handler);
    return this;
  }

  public GuiScreen onTick(Consumer<GuiScreen> handler) {
    tickHandlers.add(handler);
    return this;
  }

  /** Runs when the screen is removed, for cleanup. */
  public GuiScreen onClose(Consumer<GuiScreen> handler) {
    closeHandlers.add(handler);
    return this;
  }

  /** Draws before the native widgets. */
  public GuiScreen onRenderBackground(RenderHandler handler) {
    backgroundHandlers.add(handler);
    return this;
  }

  /** Draws after the native widgets and the components. */
  public GuiScreen onRender(RenderHandler handler) {
    renderHandlers.add(handler);
    return this;
  }

  public GuiScreen onKeyPressed(KeyHandler handler) {
    keyPressHandlers.add(handler);
    return this;
  }

  public GuiScreen onKeyReleased(KeyHandler handler) {
    keyReleaseHandlers.add(handler);
    return this;
  }

  public GuiScreen onCharTyped(CharHandler handler) {
    charHandlers.add(handler);
    return this;
  }

  public GuiScreen onMouseClicked(MouseHandler handler) {
    clickHandlers.add(handler);
    return this;
  }

  public GuiScreen onMouseReleased(MouseHandler handler) {
    releaseHandlers.add(handler);
    return this;
  }

  public GuiScreen onMouseDragged(DragHandler handler) {
    dragHandlers.add(handler);
    return this;
  }

  public GuiScreen onMouseScrolled(ScrollHandler handler) {
    scrollHandlers.add(handler);
    return this;
  }

  // ------------------------------------------------------------ ScreenController

  @Override
  public void init(NativeScreen nativeScreen, int w, int h) {
    GuiBackend backend = Gui.backend();
    boolean first = !everInitialised;
    this.host = nativeScreen;
    this.width = w;
    this.height = h;
    this.nativeTooltips = backend.features().contains(GuiFeature.NATIVE_TOOLTIPS);
    if (first) {
      everInitialised = true;
      initHandlers.forEach(hd -> hd.accept(this));
    } else {
      resizeHandlers.forEach(hd -> hd.accept(w, h));
    }
    layoutHandlers.forEach(hd -> hd.layout(this, w, h));
    root.releaseNative(null);
    for (GuiComponent c : root.children()) {
      c.buildNative(backend, nativeScreen);
    }
  }

  @Override
  public void renderBackground(GuiRenderer r, int mouseX, int mouseY, float partialTick) {
    for (RenderHandler hd : backgroundHandlers) {
      hd.render(this, r, mouseX, mouseY, partialTick);
    }
  }

  @Override
  public void render(GuiRenderer r, int mouseX, int mouseY, float partialTick) {
    hoveredComponent = null;
    for (GuiComponent c : root.children()) {
      c.sync();
    }
    for (GuiComponent c : root.children()) {
      if (c.isEffectivelyVisible()) {
        c.render(r, mouseX, mouseY, partialTick);
      }
    }
    for (RenderHandler hd : renderHandlers) {
      hd.render(this, r, mouseX, mouseY, partialTick);
    }
    findHovered(root, mouseX, mouseY);
    GuiComponent h = hoveredComponent;
    if (h != null && h.tooltip() != null && (!nativeTooltips || h.nativeWidget() == null)) {
      r.beginLayer();
      r.tooltip(Collections.singletonList(h.tooltip()), mouseX, mouseY);
      r.endLayer();
    }
  }

  private void findHovered(GuiContainer parent, int mx, int my) {
    List<GuiComponent> list = parent.children();
    for (int i = list.size() - 1; i >= 0 && hoveredComponent == null; i--) {
      GuiComponent c = list.get(i);
      if (!c.isEffectivelyVisible() || !c.contains(mx, my)) {
        continue;
      }
      if (c instanceof GuiContainer) {
        findHovered((GuiContainer) c, mx, my);
      }
      if (hoveredComponent == null && !(c instanceof GuiContainer)) {
        hoveredComponent = c;
      }
    }
  }

  @Override
  public void tick() {
    for (GuiComponent c : root.children()) {
      c.tick();
    }
    tickHandlers.forEach(hd -> hd.accept(this));
  }

  @Override
  public void removed() {
    host = null;
    everInitialised = false;
    width = 0;
    height = 0;
    root.releaseNative(null);
    closeHandlers.forEach(hd -> hd.accept(this));
  }

  @Override
  public boolean keyPressed(int key, int scancode, int modifiers) {
    for (KeyHandler hd : keyPressHandlers) {
      if (hd.key(this, key, scancode, modifiers)) {
        return true;
      }
    }
    for (GuiComponent c : reversed()) {
      if (c.isEffectivelyVisible()
          && c.isEffectivelyActive()
          && c.keyPressed(key, scancode, modifiers)) {
        return true;
      }
    }
    return false;
  }

  @Override
  public boolean keyReleased(int key, int scancode, int modifiers) {
    for (KeyHandler hd : keyReleaseHandlers) {
      if (hd.key(this, key, scancode, modifiers)) {
        return true;
      }
    }
    for (GuiComponent c : reversed()) {
      if (c.isEffectivelyVisible()
          && c.isEffectivelyActive()
          && c.keyReleased(key, scancode, modifiers)) {
        return true;
      }
    }
    return false;
  }

  @Override
  public boolean charTyped(int codePoint, int modifiers) {
    for (CharHandler hd : charHandlers) {
      if (hd.character(this, codePoint, modifiers)) {
        return true;
      }
    }
    for (GuiComponent c : reversed()) {
      if (c.isEffectivelyVisible()
          && c.isEffectivelyActive()
          && c.charTyped(codePoint, modifiers)) {
        return true;
      }
    }
    return false;
  }

  @Override
  public boolean mouseClicked(double x, double y, int button) {
    for (MouseHandler hd : clickHandlers) {
      if (hd.mouse(this, x, y, button)) {
        return true;
      }
    }
    for (GuiComponent c : reversed()) {
      if (c.isEffectivelyVisible() && c.isEffectivelyActive() && c.mouseClicked(x, y, button)) {
        return true;
      }
    }
    return false;
  }

  @Override
  public boolean mouseReleased(double x, double y, int button) {
    for (MouseHandler hd : releaseHandlers) {
      if (hd.mouse(this, x, y, button)) {
        return true;
      }
    }
    for (GuiComponent c : reversed()) {
      if (c.isEffectivelyVisible() && c.mouseReleased(x, y, button)) {
        return true;
      }
    }
    return false;
  }

  @Override
  public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
    for (DragHandler hd : dragHandlers) {
      if (hd.drag(this, x, y, button, dx, dy)) {
        return true;
      }
    }
    for (GuiComponent c : reversed()) {
      if (c.isEffectivelyVisible()
          && c.isEffectivelyActive()
          && c.mouseDragged(x, y, button, dx, dy)) {
        return true;
      }
    }
    return false;
  }

  @Override
  public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
    for (ScrollHandler hd : scrollHandlers) {
      if (hd.scroll(this, x, y, horizontal, vertical)) {
        return true;
      }
    }
    for (GuiComponent c : reversed()) {
      if (c.isEffectivelyVisible()
          && c.isEffectivelyActive()
          && c.mouseScrolled(x, y, horizontal, vertical)) {
        return true;
      }
    }
    return false;
  }

  @Override
  public void mouseMoved(double x, double y) {}

  private List<GuiComponent> reversed() {
    List<GuiComponent> copy = new ArrayList<>(root.children());
    Collections.reverse(copy);
    return copy;
  }

  // ------------------------------------------------------------ builder

  /** Builder for screens. */
  public static class Builder {
    private GuiText title = GuiText.empty();
    private GuiBackground background = GuiBackground.DEFAULT;
    private boolean pausesGame;
    private boolean closesOnEscape = true;
    private GuiScreen parent;
    private Object nativeParent;

    Builder() {}

    public Builder title(GuiText title) {
      this.title = title;
      return this;
    }

    public Builder title(String title) {
      return title(GuiText.literal(title));
    }

    public Builder background(GuiBackground background) {
      this.background = background;
      return this;
    }

    /** Pauses a single player world while the screen is open. Default false. */
    public Builder pausesGame(boolean pauses) {
      this.pausesGame = pauses;
      return this;
    }

    /** Whether Escape closes the screen. Default true. */
    public Builder closesOnEscape(boolean closes) {
      this.closesOnEscape = closes;
      return this;
    }

    /** Screen to show again after this one closes. */
    public Builder parent(GuiScreen parent) {
      this.parent = parent;
      return this;
    }

    /**
     * Native screen (a Minecraft {@code Screen}) to show again after this one closes. Use it when
     * another mod or Minecraft opens your screen.
     */
    public Builder nativeParent(Object nativeParent) {
      this.nativeParent = nativeParent;
      return this;
    }

    public GuiScreen build() {
      GuiScreen s = new GuiScreen(title);
      s.nativeParentScreen = nativeParent;
      s.background = background;
      s.pausesGame = pausesGame;
      s.closesOnEscape = closesOnEscape;
      s.parentScreen = parent;
      return s;
    }
  }
}
