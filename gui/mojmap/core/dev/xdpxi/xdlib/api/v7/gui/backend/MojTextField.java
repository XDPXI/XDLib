package dev.xdpxi.xdlib.api.v7.gui.backend;

import dev.xdpxi.xdlib.api.v7.gui.GuiText;
import dev.xdpxi.xdlib.api.v7.gui.spi.NativeTextField;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.client.gui.components.EditBox;

/** {@link NativeTextField} over a Mojang mapped {@code EditBox}. */
final class MojTextField extends MojWidget implements NativeTextField {
  private final EditBox box;
  private GuiText lastHint;

  MojTextField(MojmapBackend backend, EditBox box) {
    super(backend, box);
    this.box = box;
  }

  @Override
  public void setMessage(GuiText text) {
    // The message of an edit box is its narration. Keep the one given at creation.
  }

  @Override
  public String text() {
    return box.getValue();
  }

  @Override
  public void setText(String text) {
    box.setValue(text);
  }

  @Override
  public void setMaxLength(int length) {
    box.setMaxLength(length);
  }

  @Override
  public void setHint(GuiText hint) {
    if (hint != lastHint) {
      lastHint = hint;
      box.setHint(hint == null || hint.plain().isEmpty() && hint.kind() == GuiText.Kind.LITERAL
          ? null
          : backend.toComponent(hint));
    }
  }

  @Override
  public void setEditable(boolean editable) {
    box.setEditable(editable);
  }

  @Override
  public void setFilter(Predicate<String> filter) {
    box.setFilter(filter == null ? s -> true : filter);
  }

  @Override
  public void setResponder(Consumer<String> responder) {
    box.setResponder(responder);
  }

  @Override
  public void setTextColor(int argb) {
    box.setTextColor(argb);
  }

  @Override
  public void setCursorToEnd() {
    MojCompat.cursorToEnd(box);
  }
}
