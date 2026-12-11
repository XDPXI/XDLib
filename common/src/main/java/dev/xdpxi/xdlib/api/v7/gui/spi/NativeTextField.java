package dev.xdpxi.xdlib.api.v7.gui.spi;

import dev.xdpxi.xdlib.api.v7.gui.GuiText;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** A native text field ({@code EditBox}/{@code TextFieldWidget}). */
public interface NativeTextField extends NativeWidget {
  String text();

  void setText(String text);

  void setMaxLength(int length);

  void setHint(GuiText hint);

  void setEditable(boolean editable);

  void setFilter(Predicate<String> filter);

  void setResponder(Consumer<String> responder);

  void setTextColor(int argb);

  void setCursorToEnd();
}
