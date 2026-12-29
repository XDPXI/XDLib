package dev.xdpxi.xdlib.api.v7.gui;

import java.util.Objects;

/**
 * Namespaced resource id such as {@code minecraft:textures/gui/container/inventory.png}. A backend
 * converts it to the native id class ({@code ResourceLocation}, {@code Identifier}).
 */
public final class GuiId {
  private final String namespace;
  private final String path;

  public GuiId(String namespace, String path) {
    this.namespace = Objects.requireNonNull(namespace, "namespace");
    this.path = Objects.requireNonNull(path, "path");
  }

  public String namespace() {
    return namespace;
  }

  public String path() {
    return path;
  }

  /**
   * Parses {@code namespace:path}. A string without a colon uses the {@code minecraft} namespace.
   */
  public static GuiId of(String id) {
    int i = id.indexOf(':');
    return i < 0 ? new GuiId("minecraft", id) : new GuiId(id.substring(0, i), id.substring(i + 1));
  }

  public static GuiId of(String namespace, String path) {
    return new GuiId(namespace, path);
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) return true;
    if (!(o instanceof GuiId)) return false;
    GuiId other = (GuiId) o;
    return namespace.equals(other.namespace) && path.equals(other.path);
  }

  @Override
  public int hashCode() {
    return Objects.hash(namespace, path);
  }

  @Override
  public String toString() {
    return namespace + ":" + path;
  }
}
