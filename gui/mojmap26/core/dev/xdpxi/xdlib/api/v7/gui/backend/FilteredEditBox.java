package dev.xdpxi.xdlib.api.v7.gui.backend;

import java.util.function.Predicate;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

/**
 * Vanilla {@code EditBox} for Minecraft 26.x. Vanilla has no input filter in these versions (only
 * NeoForge adds one), so this subclass restores it: text that fails the filter is rejected.
 */
final class FilteredEditBox extends EditBox {
  Predicate<String> filter;

  FilteredEditBox(Font font, int x, int y, int w, int h, Component narration) {
    super(font, x, y, w, h, narration);
  }

  @Override
  public void insertText(String input) {
    if (filter == null) {
      super.insertText(input);
      return;
    }
    String before = getValue();
    super.insertText(input);
    if (!filter.test(getValue())) {
      super.setValue(before);
    }
  }

  @Override
  public void setValue(String value) {
    if (filter == null || filter.test(value)) {
      super.setValue(value);
    }
  }
}
