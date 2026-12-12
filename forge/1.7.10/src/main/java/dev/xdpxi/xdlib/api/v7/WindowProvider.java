package dev.xdpxi.xdlib.api.v7;

import org.lwjgl.opengl.Display;

public class WindowProvider {
  public static void init() {
    dev.xdpxi.xdlib.api.v7.Window.setProvider(
        () ->
            new dev.xdpxi.xdlib.api.v7.Window.WindowData() {
              @Override
              public void setTitle(String title) {
                Display.setTitle(title);
              }

              @Override
              public void setIcon(byte[] icon) {}

              @Override
              public int getX() {
                return Display.getX();
              }

              @Override
              public int getY() {
                return Display.getY();
              }

              @Override
              public int getWidth() {
                return Display.getWidth();
              }

              @Override
              public int getHeight() {
                return Display.getHeight();
              }
            });
  }
}
