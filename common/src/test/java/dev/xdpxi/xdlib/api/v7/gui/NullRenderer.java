package dev.xdpxi.xdlib.api.v7.gui;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/** Renderer that records calls so tests can inspect them. */
final class NullRenderer implements GuiRenderer {
  final List<String> calls = new ArrayList<>();
  final Deque<String> stack = new ArrayDeque<>();

  @Override
  public void fill(int x1, int y1, int x2, int y2, int argb) {
    calls.add("fill " + x1 + "," + y1 + "," + x2 + "," + y2);
  }

  @Override
  public void gradient(int x1, int y1, int x2, int y2, int topArgb, int bottomArgb) {
    calls.add("gradient");
  }

  @Override
  public void border(int x, int y, int width, int height, int argb) {
    calls.add("border");
  }

  @Override
  public int text(GuiText text, int x, int y, int argb, boolean shadow) {
    calls.add("text " + text.plain() + "@" + x + "," + y);
    return x + textWidth(text);
  }

  @Override
  public int wrappedText(GuiText text, int x, int y, int maxWidth, int argb, boolean shadow) {
    calls.add("wrapped " + text.plain());
    return y + 9;
  }

  @Override
  public int textWidth(GuiText text) {
    return text.plain().length() * 6;
  }

  @Override
  public int lineHeight() {
    return 9;
  }

  @Override
  public int wrappedLineCount(GuiText text, int maxWidth) {
    return 1;
  }

  @Override
  public void texture(
      GuiId texture,
      int x,
      int y,
      int width,
      int height,
      float u,
      float v,
      int rw,
      int rh,
      int tw,
      int th,
      int tint) {
    calls.add("texture " + texture);
  }

  @Override
  public void sprite(GuiId sprite, int x, int y, int width, int height) {
    calls.add("sprite " + sprite);
  }

  @Override
  public void item(String itemId, int x, int y) {
    calls.add("item " + itemId);
  }

  @Override
  public void itemStack(Object nativeStack, int x, int y) {}

  @Override
  public void itemDecorations(Object nativeStack, int x, int y) {}

  @Override
  public void playerPreview(int x, int y, int size, float lookX, float lookY) {}

  @Override
  public void tooltip(List<GuiText> lines, int mouseX, int mouseY) {
    calls.add("tooltip");
  }

  @Override
  public void pushClip(int x, int y, int width, int height) {
    calls.add("clip+");
  }

  @Override
  public void popClip() {
    calls.add("clip-");
  }

  @Override
  public void push() {
    stack.push("p");
  }

  @Override
  public void pop() {
    stack.pop();
  }

  @Override
  public void translate(float x, float y) {
    calls.add("translate " + x + "," + y);
  }

  @Override
  public void scale(float x, float y) {
    calls.add("scale " + x + "," + y);
  }

  @Override
  public void rotate(float radians) {}

  @Override
  public void beginLayer() {}

  @Override
  public void endLayer() {}

  @Override
  public int guiWidth() {
    return 320;
  }

  @Override
  public int guiHeight() {
    return 240;
  }

  @Override
  public String backendName() {
    return "null";
  }

  @Override
  public Object nativeContext() {
    return this;
  }

  @Override
  public Object nativeFont() {
    return this;
  }
}
