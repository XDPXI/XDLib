package dev.xdpxi.xdlib.api.v7.gui.backend;

import dev.xdpxi.xdlib.api.v7.gui.GuiBackground;
import dev.xdpxi.xdlib.api.v7.gui.spi.NativeScreen;
import dev.xdpxi.xdlib.api.v7.gui.spi.NativeWidget;
import dev.xdpxi.xdlib.api.v7.gui.spi.ScreenController;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;

/**
 * The real Minecraft screen that hosts a {@code GuiScreen}. It extends vanilla {@code Screen}, so
 * widgets, focus, narration and rendering order are vanilla. It forwards events to the controller.
 */
public final class HostScreen extends Screen {
  private final MojmapBackend backend;
  private final ScreenController controller;
  private final NativeScreen host = new Host();
  private int lastMouseX;
  private int lastMouseY;
  private float lastDelta;

  HostScreen(MojmapBackend backend, ScreenController controller) {
    super(backend.toComponent(controller.title()));
    this.backend = backend;
    this.controller = controller;
  }

  public ScreenController controller() {
    return controller;
  }

  private final class Host implements NativeScreen {
    @Override
    public Object handle() {
      return HostScreen.this;
    }

    @Override
    public void addWidget(NativeWidget widget) {
      addRenderableWidget((AbstractWidget) widget.handle());
    }

    @Override
    public void removeWidget(NativeWidget widget) {
      HostScreen.this.removeWidget((AbstractWidget) widget.handle());
    }

    @Override
    public int width() {
      return width;
    }

    @Override
    public int height() {
      return height;
    }

    @Override
    public void rebuild() {
      rebuildWidgets();
    }

    @Override
    public void close() {
      onClose();
    }
  }

  @Override
  protected void init() {
    controller.init(host, width, height);
  }

  @Override
  public void tick() {
    super.tick();
    controller.tick();
  }

  @Override
  public void removed() {
    super.removed();
    controller.removed();
  }

  @Override
  public void onClose() {
    Object nativeParent = controller.nativeParent();
    if (nativeParent != null && minecraft != null) {
      minecraft.setScreen((Screen) nativeParent);
      return;
    }
    ScreenController parent = controller.parent();
    if (parent != null && minecraft != null) {
      minecraft.setScreen(new HostScreen(backend, parent));
    } else {
      super.onClose();
    }
  }

  @Override
  public boolean isPauseScreen() {
    return controller.pausesGame();
  }

  @Override
  public boolean shouldCloseOnEsc() {
    return controller.closesOnEscape();
  }

  // ------------------------------------------------------------ rendering

  @Override
  public void renderBackground(GuiGraphics graphics) {
    GuiBackground mode = controller.background();
    if (mode == GuiBackground.DEFAULT) {
      super.renderBackground(graphics);
    } else if (mode == GuiBackground.TRANSPARENT) {
      graphics.fillGradient(0, 0, width, height, -1072689136, -804253680);
    }
    controller.renderBackground(new MojRenderer(backend, graphics), lastMouseX, lastMouseY, lastDelta);
  }

  @Override
  public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    lastMouseX = mouseX;
    lastMouseY = mouseY;
    lastDelta = partialTick;
    super.render(graphics, mouseX, mouseY, partialTick);
    controller.render(new MojRenderer(backend, graphics), mouseX, mouseY, partialTick);
  }

  // ------------------------------------------------------------ input
  // Vanilla widgets get the event first, so a focused text field keeps typed keys.

  @Override
  public boolean keyPressed(int key, int scancode, int modifiers) {
    return super.keyPressed(key, scancode, modifiers) || controller.keyPressed(key, scancode, modifiers);
  }

  @Override
  public boolean keyReleased(int key, int scancode, int modifiers) {
    return super.keyReleased(key, scancode, modifiers) || controller.keyReleased(key, scancode, modifiers);
  }

  @Override
  public boolean charTyped(char c, int modifiers) {
    return super.charTyped(c, modifiers) || controller.charTyped(c, modifiers);
  }

  @Override
  public boolean mouseClicked(double x, double y, int button) {
    return super.mouseClicked(x, y, button) || controller.mouseClicked(x, y, button);
  }

  @Override
  public boolean mouseReleased(double x, double y, int button) {
    return super.mouseReleased(x, y, button) || controller.mouseReleased(x, y, button);
  }

  @Override
  public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
    return super.mouseDragged(x, y, button, dx, dy) || controller.mouseDragged(x, y, button, dx, dy);
  }

  @Override
  public boolean mouseScrolled(double x, double y, double amount) {
    return super.mouseScrolled(x, y, amount) || controller.mouseScrolled(x, y, 0, amount);
  }

  @Override
  public void mouseMoved(double x, double y) {
    super.mouseMoved(x, y);
    controller.mouseMoved(x, y);
  }
}
