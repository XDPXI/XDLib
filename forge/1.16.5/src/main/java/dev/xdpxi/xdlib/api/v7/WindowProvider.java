package dev.xdpxi.xdlib.api.v7;

import net.minecraft.client.MainWindow;
import net.minecraft.client.Minecraft;

public class WindowProvider {
  public static void init() {
    dev.xdpxi.xdlib.api.v7.Window.setProvider(
        () -> {
          Minecraft client = Minecraft.getInstance();

          MainWindow window = client.getWindow();
          return new dev.xdpxi.xdlib.api.v7.Window.WindowData() {
            @Override
            public void setTitle(String title) {
              org.lwjgl.glfw.GLFW.glfwSetWindowTitle(window.getWindow(), title);
            }

            @Override
            public void setIcon(byte[] icon) {}

            @Override
            public int getX() {
              return window.getX();
            }

            @Override
            public int getY() {
              return window.getY();
            }

            @Override
            public int getWidth() {
              return window.getWidth();
            }

            @Override
            public int getHeight() {
              return window.getHeight();
            }
          };
        });
  }
}
