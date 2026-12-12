package dev.xdpxi.xdlib.api.v7.gui.backend;

import dev.xdpxi.xdlib.api.v7.gui.GuiText;
import dev.xdpxi.xdlib.api.v7.gui.spi.NativeTextField;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiTextField;

/** {@link NativeTextField} over a vanilla {@code GuiTextField}. */
final class LegacyTextField extends LegacyWidget implements NativeTextField {
  private final GuiTextField box;
  private GuiText hint;
  private String hintString = "";
  private Consumer<String> responder;
  private Predicate<String> filter;

  LegacyTextField(LegacyBackend backend, GuiTextField box) {
    super(backend);
    this.box = box;
  }

  @Override
  public Object handle() {
    return box;
  }

  @Override
  int x() {
    return box.xPosition;
  }

  @Override
  int y() {
    return box.yPosition;
  }

  @Override
  int width() {
    return box.width;
  }

  @Override
  int height() {
    return box.height;
  }

  @Override
  void draw(Minecraft mc, int mouseX, int mouseY, float partialTicks) {
    box.setVisible(visible);
    hovered = contains(mouseX, mouseY);
    box.drawTextBox();
    if (visible && box.getText().isEmpty() && !box.isFocused() && !hintString.isEmpty()) {
      int textX = box.getEnableBackgroundDrawing() ? box.xPosition + 4 : box.xPosition;
      int textY = box.getEnableBackgroundDrawing() ? box.yPosition + (box.height - 8) / 2 : box.yPosition;
      mc.fontRenderer.drawStringWithShadow(hintString, textX, textY, 0xFF707070);
    }
  }

  @Override
  boolean mouseClicked(Minecraft mc, int mouseX, int mouseY, int button) {
    boolean inside = contains(mouseX, mouseY);
    box.mouseClicked(mouseX, mouseY, button);
    return inside;
  }

  @Override
  boolean keyTyped(char typedChar, int keyCode) {
    if (!box.isFocused()) {
      return false;
    }
    // Minecraft 1.7.10 text fields have no filter or responder, so this class checks the text.
    String before = box.getText();
    boolean handled = box.textboxKeyTyped(typedChar, keyCode);
    String after = box.getText();
    if (!after.equals(before)) {
      if (filter != null && !filter.test(after)) {
        box.setText(before);
        box.setCursorPositionEnd();
      } else if (responder != null) {
        responder.accept(after);
      }
    }
    return handled;
  }

  @Override
  void tick() {
    box.updateCursorCounter();
  }

  @Override
  public void setBounds(int x, int y, int width, int height) {
    box.xPosition = x;
    box.yPosition = y;
    box.width = width;
    box.height = height;
  }

  @Override
  public void setActive(boolean active) {
    box.setEnabled(active);
  }

  @Override
  public void setMessage(GuiText text) {
    // The message of a text field is its narration. Keep the one given at creation.
  }

  @Override
  public boolean isFocused() {
    return box.isFocused();
  }

  @Override
  public void setFocused(boolean focused) {
    box.setFocused(focused);
  }

  @Override
  public String text() {
    return box.getText();
  }

  @Override
  public void setText(String text) {
    String before = box.getText();
    box.setText(text);
    String after = box.getText();
    if (responder != null && !after.equals(before)) {
      responder.accept(after);
    }
  }

  @Override
  public void setMaxLength(int length) {
    box.setMaxStringLength(length);
  }

  @Override
  public void setHint(GuiText hint) {
    if (hint != this.hint) {
      this.hint = hint;
      boolean empty =
          hint == null || (hint.kind() == GuiText.Kind.LITERAL && hint.plain().isEmpty());
      hintString = empty ? "" : backend.toText(hint).getFormattedText();
    }
  }

  @Override
  public void setEditable(boolean editable) {
    box.setEnabled(editable);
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
  public void setTextColor(int argb) {
    box.setTextColor(argb);
  }

  @Override
  public void setCursorToEnd() {
    box.setCursorPositionEnd();
  }
}
