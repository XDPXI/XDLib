package dev.xdpxi.xdlib.api.v7.gui.backend;

import dev.xdpxi.xdlib.api.v7.gui.GuiText;
import dev.xdpxi.xdlib.api.v7.gui.spi.NativeTextField;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiPageButtonList;
import net.minecraft.client.gui.GuiTextField;

/** {@link NativeTextField} over a vanilla {@code GuiTextField}. */
final class LegacyTextField extends LegacyWidget implements NativeTextField {
  private final GuiTextField box;
  private GuiText hint;
  private String hintString = "";
  private Consumer<String> responder;

  LegacyTextField(LegacyBackend backend, GuiTextField box) {
    super(backend);
    this.box = box;
    box.setGuiResponder(
        new GuiPageButtonList.GuiResponder() {
          @Override
          public void setEntryValue(int id, boolean value) {}

          @Override
          public void setEntryValue(int id, float value) {}

          @Override
          public void setEntryValue(int id, String value) {
            if (responder != null) {
              responder.accept(value);
            }
          }
        });
  }

  @Override
  public Object handle() {
    return box;
  }

  @Override
  int x() {
    return box.x;
  }

  @Override
  int y() {
    return box.y;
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
      int textX = box.getEnableBackgroundDrawing() ? box.x + 4 : box.x;
      int textY = box.getEnableBackgroundDrawing() ? box.y + (box.height - 8) / 2 : box.y;
      mc.fontRenderer.drawStringWithShadow(hintString, textX, textY, 0xFF707070);
    }
  }

  @Override
  boolean mouseClicked(Minecraft mc, int mouseX, int mouseY, int button) {
    return box.mouseClicked(mouseX, mouseY, button);
  }

  @Override
  boolean keyTyped(char typedChar, int keyCode) {
    return box.isFocused() && box.textboxKeyTyped(typedChar, keyCode);
  }

  @Override
  void tick() {
    box.updateCursorCounter();
  }

  @Override
  public void setBounds(int x, int y, int width, int height) {
    box.x = x;
    box.y = y;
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
    box.setText(text);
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
    box.setValidator(filter == null ? s -> true : filter::test);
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
