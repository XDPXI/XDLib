package dev.xdpxi.xdlib.api.v7.message;

import dev.xdpxi.xdlib.api.v7.gui.GuiRenderer;
import dev.xdpxi.xdlib.api.v7.gui.GuiText;

/** Replaces how one line of a message is drawn. The pose is already applied. Client side only. */
public interface MessageLineRenderer {
  void render(Message message, GuiRenderer renderer, GuiText line, int y, int argb);
}
