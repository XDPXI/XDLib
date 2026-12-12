package dev.xdpxi.xdlib.api.v7.gui.backend;

import dev.xdpxi.xdlib.api.v7.gui.GuiText;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;

/** {@link LegacyWidget} over a vanilla {@code GuiButton}. */
final class LegacyButton extends LegacyWidget {
  final GuiButton button;
  private final Runnable onPress;
  private GuiText lastMessage;

  LegacyButton(LegacyBackend backend, GuiButton button, Runnable onPress) {
    super(backend);
    this.button = button;
    this.onPress = onPress;
  }

  @Override
  public Object handle() {
    return button;
  }

  @Override
  int x() {
    return button.xPosition;
  }

  @Override
  int y() {
    return button.yPosition;
  }

  @Override
  int width() {
    return button.width;
  }

  @Override
  int height() {
    return button.height;
  }

  @Override
  void draw(Minecraft mc, int mouseX, int mouseY, float partialTicks) {
    button.visible = visible;
    hovered = contains(mouseX, mouseY);
    button.drawButton(mc, mouseX, mouseY);
  }

  @Override
  boolean mouseClicked(Minecraft mc, int mouseX, int mouseY, int buttonIndex) {
    if (buttonIndex == 0 && button.mousePressed(mc, mouseX, mouseY)) {
      button.playPressSound(mc.getSoundHandler());
      if (onPress != null) {
        onPress.run();
      }
      return true;
    }
    return false;
  }

  @Override
  public void setBounds(int x, int y, int width, int height) {
    button.xPosition = x;
    button.yPosition = y;
    button.width = width;
    button.height = height;
  }

  @Override
  public void setActive(boolean active) {
    button.enabled = active;
  }

  @Override
  public void setMessage(GuiText text) {
    if (text != lastMessage) {
      lastMessage = text;
      button.displayString = backend.toText(text).getFormattedText();
    }
  }

  @Override
  public boolean isFocused() {
    return false;
  }

  @Override
  public void setFocused(boolean focused) {}
}
