package dev.xdpxi.xdlib.api.v7.gui.backend;

import dev.xdpxi.xdlib.api.v7.gui.GuiBackground;
import dev.xdpxi.xdlib.api.v7.gui.spi.NativeScreen;
import dev.xdpxi.xdlib.api.v7.gui.spi.NativeWidget;
import dev.xdpxi.xdlib.api.v7.gui.spi.ScreenController;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;

/**
 * The real Minecraft screen that hosts a {@code GuiScreen}. It extends vanilla {@code Screen}, so
 * widgets, focus, narration and rendering order are vanilla. It forwards events to the controller.
 */
public final class HostScreen extends Screen {
  private final MojmapBackend backend;
  private final ScreenController controller;
  private final NativeScreen host = new Host();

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
      MojCompat.setScreen((Screen) nativeParent);
      return;
    }
    ScreenController parent = controller.parent();
    if (parent != null && minecraft != null) {
      MojCompat.setScreen(new HostScreen(backend, parent));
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
  public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
    GuiBackground mode = controller.background();
    if (mode == GuiBackground.DEFAULT) {
      super.extractBackground(graphics, mouseX, mouseY, partialTick);
    } else if (mode == GuiBackground.TRANSPARENT) {
      graphics.fillGradient(0, 0, width, height, -1072689136, -804253680);
    }
    controller.renderBackground(new MojRenderer(backend, graphics), mouseX, mouseY, partialTick);
  }

  @Override
  public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
    super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    controller.render(new MojRenderer(backend, graphics), mouseX, mouseY, partialTick);
  }

  // ------------------------------------------------------------ input
  // Minecraft 1.21.9+ passes input as event records. Vanilla widgets get the event first, so a focused text field keeps typed keys.

  @Override
  public boolean keyPressed(KeyEvent event) {
    return super.keyPressed(event) || controller.keyPressed(event.key(), event.scancode(), event.modifiers());
  }

  @Override
  public boolean keyReleased(KeyEvent event) {
    return super.keyReleased(event) || controller.keyReleased(event.key(), event.scancode(), event.modifiers());
  }

  @Override
  public boolean charTyped(CharacterEvent event) {
    return super.charTyped(event) || controller.charTyped(event.codepoint(), 0);
  }

  @Override
  public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
    return super.mouseClicked(event, doubleClick) || controller.mouseClicked(event.x(), event.y(), event.button());
  }

  @Override
  public boolean mouseReleased(MouseButtonEvent event) {
    return super.mouseReleased(event) || controller.mouseReleased(event.x(), event.y(), event.button());
  }

  @Override
  public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
    return super.mouseDragged(event, dx, dy) || controller.mouseDragged(event.x(), event.y(), event.button(), dx, dy);
  }

  @Override
  public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
    return super.mouseScrolled(x, y, horizontal, vertical) || controller.mouseScrolled(x, y, horizontal, vertical);
  }

  @Override
  public void mouseMoved(double x, double y) {
    super.mouseMoved(x, y);
    controller.mouseMoved(x, y);
  }
}
