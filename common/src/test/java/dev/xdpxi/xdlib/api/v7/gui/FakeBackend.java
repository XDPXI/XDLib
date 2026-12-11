package dev.xdpxi.xdlib.api.v7.gui;

import dev.xdpxi.xdlib.api.v7.gui.spi.GuiBackend;
import dev.xdpxi.xdlib.api.v7.gui.spi.NativeScreen;
import dev.xdpxi.xdlib.api.v7.gui.spi.NativeTextField;
import dev.xdpxi.xdlib.api.v7.gui.spi.NativeWidget;
import dev.xdpxi.xdlib.api.v7.gui.spi.ScreenController;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** In memory backend that records what the API asks of a native screen. */
final class FakeBackend implements GuiBackend {
  final List<FakeWidget> created = new ArrayList<>();
  final Set<GuiFeature> features = EnumSet.of(GuiFeature.NATIVE_TOOLTIPS);
  FakeScreen screen;
  ScreenController controller;
  boolean hudHidden;
  boolean screenOpen;

  /** Widget that stores everything it was told. */
  static class FakeWidget implements NativeWidget {
    int x;
    int y;
    int width;
    int height;
    boolean visible = true;
    boolean active = true;
    boolean focused;
    GuiText message;
    GuiText tooltip;
    Runnable onPress;

    @Override
    public Object handle() {
      return this;
    }

    @Override
    public void setBounds(int x, int y, int width, int height) {
      this.x = x;
      this.y = y;
      this.width = width;
      this.height = height;
    }

    @Override
    public void setVisible(boolean visible) {
      this.visible = visible;
    }

    @Override
    public void setActive(boolean active) {
      this.active = active;
    }

    @Override
    public void setMessage(GuiText text) {
      this.message = text;
    }

    @Override
    public void setTooltip(GuiText text) {
      this.tooltip = text;
    }

    @Override
    public boolean isFocused() {
      return focused;
    }

    @Override
    public void setFocused(boolean focused) {
      this.focused = focused;
    }

    @Override
    public boolean isHovered() {
      return false;
    }
  }

  static final class FakeField extends FakeWidget implements NativeTextField {
    String text = "";
    int maxLength;
    GuiText hint;
    boolean editable = true;
    Predicate<String> filter;
    Consumer<String> responder;

    @Override
    public String text() {
      return text;
    }

    @Override
    public void setText(String text) {
      if (filter == null || filter.test(text)) {
        this.text = text;
        if (responder != null) {
          responder.accept(text);
        }
      }
    }

    @Override
    public void setMaxLength(int length) {
      this.maxLength = length;
    }

    @Override
    public void setHint(GuiText hint) {
      this.hint = hint;
    }

    @Override
    public void setEditable(boolean editable) {
      this.editable = editable;
    }

    @Override
    public void setFilter(Predicate<String> filter) {
      this.filter = filter;
    }

    @Override
    public void setResponder(Consumer<String> responder) {
      this.responder = responder;
    }

    @Override
    public void setTextColor(int argb) {}

    @Override
    public void setCursorToEnd() {}
  }

  final class FakeScreen implements NativeScreen {
    final List<NativeWidget> widgets = new ArrayList<>();
    int width = 320;
    int height = 240;
    boolean closed;

    @Override
    public Object handle() {
      return this;
    }

    @Override
    public void addWidget(NativeWidget widget) {
      widgets.add(widget);
    }

    @Override
    public void removeWidget(NativeWidget widget) {
      widgets.remove(widget);
    }

    @Override
    public int width() {
      return width;
    }

    @Override
    public int height() {
      return height;
    }

    @Override
    public void rebuild() {
      widgets.clear();
      controller.init(this, width, height);
    }

    @Override
    public void close() {
      closed = true;
      controller.removed();
      screen = null;
      screenOpen = false;
    }
  }

  @Override
  public String name() {
    return "fake";
  }

  @Override
  public String minecraftVersion() {
    return "0.0";
  }

  @Override
  public String loader() {
    return "test";
  }

  @Override
  public Set<GuiFeature> features() {
    return features;
  }

  @Override
  public void open(ScreenController c) {
    controller = c;
    screen = new FakeScreen();
    screenOpen = true;
    c.init(screen, screen.width, screen.height);
  }

  @Override
  public Object createNativeScreen(ScreenController controller) {
    return new FakeScreen();
  }

  @Override
  public void closeCurrent() {
    if (screen != null) {
      screen.close();
    }
  }

  @Override
  public Object currentNativeScreen() {
    return screen;
  }

  @Override
  public ScreenController currentController() {
    return screen == null ? null : controller;
  }

  @Override
  public NativeWidget createButton(GuiText message, int x, int y, int w, int h, Runnable onPress) {
    FakeWidget widget = new FakeWidget();
    widget.message = message;
    widget.onPress = onPress;
    widget.setBounds(x, y, w, h);
    created.add(widget);
    return widget;
  }

  @Override
  public NativeTextField createTextField(GuiText narration, int x, int y, int w, int h) {
    FakeField field = new FakeField();
    field.setBounds(x, y, w, h);
    created.add(field);
    return field;
  }

  @Override
  public NativeWidget wrap(Object nativeWidget) {
    return (NativeWidget) nativeWidget;
  }

  @Override
  public int guiWidth() {
    return 320;
  }

  @Override
  public int guiHeight() {
    return 240;
  }

  @Override
  public double guiScale() {
    return 2;
  }

  @Override
  public boolean isHudHidden() {
    return hudHidden;
  }

  @Override
  public boolean isDebugOverlayOpen() {
    return false;
  }

  @Override
  public boolean isScreenOpen() {
    return screenOpen;
  }

  @Override
  public Object toNativeText(GuiText text) {
    return text.plain();
  }

  @Override
  public int textWidth(GuiText text) {
    return text.plain().length() * 6;
  }

  @Override
  public int lineHeight() {
    return 9;
  }
}
