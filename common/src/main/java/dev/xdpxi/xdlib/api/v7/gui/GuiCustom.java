package dev.xdpxi.xdlib.api.v7.gui;

/**
 * A component with user supplied rendering and input handlers. Use it for anything vanilla has no
 * widget for. Draw with the {@link GuiRenderer} or reach the native context with {@link
 * GuiRenderer#nativeContext()}.
 */
public class GuiCustom extends GuiComponent {
  /** Draw callback. */
  @FunctionalInterface
  public interface RenderHandler {
    void render(GuiCustom self, GuiRenderer renderer, int mouseX, int mouseY, float partialTick);
  }

  /** Mouse button callback. Return true to consume the event. */
  @FunctionalInterface
  public interface ClickHandler {
    boolean click(GuiCustom self, double x, double y, int button);
  }

  /** Scroll callback. Return true to consume the event. */
  @FunctionalInterface
  public interface ScrollHandler {
    boolean scroll(GuiCustom self, double x, double y, double horizontal, double vertical);
  }

  /** Key callback. Return true to consume the event. */
  @FunctionalInterface
  public interface KeyHandler {
    boolean key(GuiCustom self, int key, int scancode, int modifiers);
  }

  private RenderHandler onRender;
  private ClickHandler onClick;
  private ClickHandler onRelease;
  private ScrollHandler onScroll;
  private KeyHandler onKey;
  private Runnable onTick;

  GuiCustom() {}

  @Override
  protected void render(GuiRenderer r, int mouseX, int mouseY, float partialTick) {
    if (onRender != null) {
      onRender.render(this, r, mouseX, mouseY, partialTick);
    }
  }

  @Override
  protected void tick() {
    if (onTick != null) {
      onTick.run();
    }
  }

  @Override
  protected boolean mouseClicked(double x, double y, int button) {
    return onClick != null && contains(x, y) && onClick.click(this, x, y, button);
  }

  @Override
  protected boolean mouseReleased(double x, double y, int button) {
    return onRelease != null && onRelease.click(this, x, y, button);
  }

  @Override
  protected boolean mouseScrolled(double x, double y, double h, double v) {
    return onScroll != null && contains(x, y) && onScroll.scroll(this, x, y, h, v);
  }

  @Override
  protected boolean keyPressed(int key, int scancode, int modifiers) {
    return onKey != null && onKey.key(this, key, scancode, modifiers);
  }

  /** Builder for custom components. */
  public static class Builder extends GuiComponent.Builder<Builder, GuiCustom> {
    Builder(GuiCustom c) {
      super(c);
    }

    @Override
    protected Builder self() {
      return this;
    }

    public Builder onRender(RenderHandler handler) {
      component.onRender = handler;
      return this;
    }

    public Builder onClick(ClickHandler handler) {
      component.onClick = handler;
      return this;
    }

    public Builder onRelease(ClickHandler handler) {
      component.onRelease = handler;
      return this;
    }

    public Builder onScroll(ScrollHandler handler) {
      component.onScroll = handler;
      return this;
    }

    public Builder onKey(KeyHandler handler) {
      component.onKey = handler;
      return this;
    }

    public Builder onTick(Runnable handler) {
      component.onTick = handler;
      return this;
    }
  }
}
