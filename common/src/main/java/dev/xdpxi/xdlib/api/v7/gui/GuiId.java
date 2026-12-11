package dev.xdpxi.xdlib.api.v7.gui;

import java.util.Objects;

/**
 * Namespaced resource id such as {@code minecraft:textures/gui/container/inventory.png}. A backend
 * converts it to the native id class ({@code ResourceLocation}, {@code Identifier}).
 */
public record GuiId(String namespace, String path) {
  public GuiId {
    Objects.requireNonNull(namespace, "namespace");
    Objects.requireNonNull(path, "path");
  }

  /** Parses {@code namespace:path}. A string without a colon uses the {@code minecraft} namespace. */
  public static GuiId of(String id) {
    int i = id.indexOf(':');
    return i < 0 ? new GuiId("minecraft", id) : new GuiId(id.substring(0, i), id.substring(i + 1));
  }

  public static GuiId of(String namespace, String path) {
    return new GuiId(namespace, path);
  }

  @Override
  public String toString() {
    return namespace + ":" + path;
  }
}
