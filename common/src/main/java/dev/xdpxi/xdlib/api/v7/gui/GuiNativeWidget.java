package dev.xdpxi.xdlib.api.v7.gui;

import dev.xdpxi.xdlib.api.v7.gui.spi.GuiBackend;
import dev.xdpxi.xdlib.api.v7.gui.spi.NativeWidget;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Escape hatch: puts any native widget on a {@link GuiScreen}. Use it for vanilla widgets the API
 * does not wrap (sliders, checkboxes, selection lists, your own subclasses of {@code
 * AbstractWidget}).
 *
 * <p>The widget is created by a factory, because Minecraft clears widgets when the screen resizes
 * and the API builds them again.
 *
 * <pre>{@code
 * // Mojang names
 * GuiNativeWidget w = Gui.nativeWidget(() -> new MyWidget(10, 10, 100, 20)).build();
 * }</pre>
 */
public class GuiNativeWidget extends GuiComponent {
  private Supplier<Object> factory;
  private boolean manageBounds;

  GuiNativeWidget() {}

  @Override
  protected NativeWidget createNative(GuiBackend backend) {
    return backend.wrap(factory.get());
  }

  @Override
  public void sync() {
    NativeWidget w = nativeWidget();
    if (w == null) {
      return;
    }
    if (manageBounds) {
      w.setBounds(absX(), absY(), width(), height());
    }
    w.setVisible(isEffectivelyVisible());
    w.setActive(isEffectivelyActive());
  }

  /** Builder for native widget wrappers. */
  public static class Builder extends GuiComponent.Builder<Builder, GuiNativeWidget> {
    Builder(GuiNativeWidget w, Supplier<Object> factory) {
      super(w);
      w.factory = Objects.requireNonNull(factory, "factory");
    }

    @Override
    protected Builder self() {
      return this;
    }

    @Override
    public Builder position(int x, int y) {
      component.manageBounds = true;
      return super.position(x, y);
    }

    @Override
    public Builder size(int width, int height) {
      component.manageBounds = true;
      return super.size(width, height);
    }
  }
}
