package dev.xdpxi.xdlib.api.v7.gui.backend;

import dev.xdpxi.xdlib.api.v7.gui.GuiBackground;
import dev.xdpxi.xdlib.api.v7.gui.spi.NativeScreen;
import dev.xdpxi.xdlib.api.v7.gui.spi.NativeWidget;
import dev.xdpxi.xdlib.api.v7.gui.spi.ScreenController;
import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.Widget;

/**
 * The real Minecraft screen that hosts a {@code GuiScreen}. It extends vanilla {@code Screen}, so
 * widgets, focus, narration and rendering order are vanilla. It forwards events to the controller.
 */
public final class HostScreen extends Screen {
  private final LegacyBackend backend;
  private final ScreenController controller;
  private final NativeScreen host = new Host();

  HostScreen(LegacyBackend backend, ScreenController controller) {
    super(backend.toText(controller.title()));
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
      addButton((Widget) widget.handle());
    }

    @Override
    public void removeWidget(NativeWidget widget) {
      Widget handle = (Widget) widget.handle();
      buttons.remove(handle);
      children.remove(handle);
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
      init(minecraft, width, height);
    }

    @Override
    public void close() {
      HostScreen.this.onClose();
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
  // Minecraft 1.19 screens draw their own background, then call super.render for the widgets.

  @Override
  public void render(MatrixStack matrices, int mouseX, int mouseY, float delta) {
    LegacyRenderer renderer = new LegacyRenderer(backend, matrices);
    GuiBackground mode = controller.background();
    if (mode == GuiBackground.DEFAULT) {
      renderBackground(matrices);
    } else if (mode == GuiBackground.TRANSPARENT) {
      renderer.gradient(0, 0, width, height, -1072689136, -804253680);
    }
    controller.renderBackground(renderer, mouseX, mouseY, delta);
    super.render(matrices, mouseX, mouseY, delta);
    controller.render(renderer, mouseX, mouseY, delta);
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
