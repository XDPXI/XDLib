package dev.xdpxi.xdlib.api.v7.gui;

import dev.xdpxi.xdlib.api.v7.gui.spi.GuiBackend;
import dev.xdpxi.xdlib.api.v7.gui.spi.NativeTextField;
import dev.xdpxi.xdlib.api.v7.gui.spi.NativeWidget;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * A native Minecraft text field ({@code EditBox} / {@code TextFieldWidget}). Cursor, selection,
 * clipboard, key repeat and the blinking caret are all vanilla.
 */
public class GuiTextField extends GuiComponent {
  private static final int KEY_ENTER = 257;
  private static final int KEY_KP_ENTER = 335;

  private String text = "";
  private GuiText hint = GuiText.empty();
  private int maxLength = 32;
  private boolean editable = true;
  private Predicate<String> filter;
  private Consumer<String> onChange;
  private Consumer<String> onSubmit;
  private int textColor = 0xFFE0E0E0;

  GuiTextField() {
    setSize(150, 20);
  }

  /** Current text. Reads from the native field when it exists. */
  public String text() {
    NativeWidget w = nativeWidget();
    return w instanceof NativeTextField ? ((NativeTextField) w).text() : text;
  }

  public void setText(String value) {
    this.text = value == null ? "" : value;
    NativeWidget w = nativeWidget();
    if (w instanceof NativeTextField) {
      ((NativeTextField) w).setText(this.text);
    }
  }

  public void setHint(GuiText hint) {
    this.hint = hint == null ? GuiText.empty() : hint;
    sync();
  }

  public void setMaxLength(int maxLength) {
    this.maxLength = maxLength;
    sync();
  }

  public void setEditable(boolean editable) {
    this.editable = editable;
    sync();
  }

  public void setFilter(Predicate<String> filter) {
    this.filter = filter;
  }

  public void setOnChange(Consumer<String> onChange) {
    this.onChange = onChange;
  }

  public void setOnSubmit(Consumer<String> onSubmit) {
    this.onSubmit = onSubmit;
  }

  public void setTextColor(int argb) {
    this.textColor = argb;
    sync();
  }

  /** Gives the field keyboard focus. */
  public void focus() {
    NativeWidget w = nativeWidget();
    if (w != null) {
      w.setFocused(true);
    }
  }

  public boolean isFocused() {
    NativeWidget w = nativeWidget();
    return w != null && w.isFocused();
  }

  @Override
  protected NativeWidget createNative(GuiBackend backend) {
    NativeTextField f = backend.createTextField(hint, absX(), absY(), width(), height());
    f.setMaxLength(maxLength);
    f.setText(text);
    f.setFilter(filter);
    f.setResponder(
        value -> {
          text = value;
          if (onChange != null) {
            onChange.accept(value);
          }
        });
    return f;
  }

  @Override
  protected void onSync(NativeWidget widget) {
    NativeTextField f = (NativeTextField) widget;
    f.setHint(hint);
    f.setEditable(editable);
    f.setTextColor(textColor);
  }

  @Override
  protected boolean keyPressed(int key, int scancode, int modifiers) {
    if ((key == KEY_ENTER || key == KEY_KP_ENTER) && isFocused() && onSubmit != null) {
      onSubmit.accept(text());
      return true;
    }
    return false;
  }

  /** Builder for text fields. */
  public static class Builder extends GuiComponent.Builder<Builder, GuiTextField> {
    Builder(GuiTextField f) {
      super(f);
    }

    @Override
    protected Builder self() {
      return this;
    }

    public Builder text(String text) {
      component.text = text == null ? "" : text;
      return this;
    }

    /** Grey placeholder shown while the field is empty. */
    public Builder hint(GuiText hint) {
      component.hint = hint == null ? GuiText.empty() : hint;
      return this;
    }

    public Builder hint(String hint) {
      return hint(GuiText.literal(hint));
    }

    public Builder maxLength(int length) {
      component.maxLength = length;
      return this;
    }

    public Builder editable(boolean editable) {
      component.editable = editable;
      return this;
    }

    /** Only text for which the predicate returns true is accepted. */
    public Builder filter(Predicate<String> filter) {
      component.filter = filter;
      return this;
    }

    public Builder textColor(int argb) {
      component.textColor = argb;
      return this;
    }

    public Builder onChange(Consumer<String> handler) {
      component.onChange = handler;
      return this;
    }

    /** Called when Enter is pressed in the focused field. */
    public Builder onSubmit(Consumer<String> handler) {
      component.onSubmit = handler;
      return this;
    }
  }
}
