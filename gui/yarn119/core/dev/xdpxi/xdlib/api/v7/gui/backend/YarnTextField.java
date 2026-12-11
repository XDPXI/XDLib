package dev.xdpxi.xdlib.api.v7.gui.backend;

import dev.xdpxi.xdlib.api.v7.gui.GuiText;
import dev.xdpxi.xdlib.api.v7.gui.spi.NativeTextField;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.client.gui.widget.TextFieldWidget;

/** {@link NativeTextField} over a Yarn mapped {@code TextFieldWidget}. */
final class YarnTextField extends YarnWidget implements NativeTextField {
  private final TextFieldWidget box;
  private GuiText lastHint;

  YarnTextField(YarnBackend backend, TextFieldWidget box) {
    super(backend, box);
    this.box = box;
  }

  @Override
  public void setMessage(GuiText text) {
    // The message of a text field is its narration. Keep the one given at creation.
  }

  @Override
  public String text() {
    return box.getText();
  }

  @Override
  public void setText(String text) {
    box.setText(text);
  }

  @Override
  public void setMaxLength(int length) {
    box.setMaxLength(length);
  }

  @Override
  public void setHint(GuiText hint) {
    if (hint != lastHint) {
      lastHint = hint;
      boolean empty = hint == null || (hint.kind() == GuiText.Kind.LITERAL && hint.plain().isEmpty());
      YarnCompat.setHint(box, empty ? null : backend.toText(hint));
    }
  }

  @Override
  public void setEditable(boolean editable) {
    box.setEditable(editable);
  }

  @Override
  public void setFilter(Predicate<String> filter) {
    box.setTextPredicate(filter == null ? s -> true : filter);
  }

  @Override
  public void setResponder(Consumer<String> responder) {
    box.setChangedListener(
        value -> {
          YarnCompat.textChanged(box, value);
          responder.accept(value);
        });
  }

  @Override
  public void setTextColor(int argb) {
    box.setEditableColor(argb);
  }

  @Override
  public void setCursorToEnd() {
    box.setCursorToEnd();
  }
}
