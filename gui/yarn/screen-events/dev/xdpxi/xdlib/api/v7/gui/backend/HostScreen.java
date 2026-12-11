package dev.xdpxi.xdlib.api.v7.gui.backend;

import dev.xdpxi.xdlib.api.v7.gui.GuiBackground;
import dev.xdpxi.xdlib.api.v7.gui.spi.NativeScreen;
import dev.xdpxi.xdlib.api.v7.gui.spi.NativeWidget;
import dev.xdpxi.xdlib.api.v7.gui.spi.ScreenController;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;

/**
 * The real Minecraft screen that hosts a {@code GuiScreen}. It extends vanilla {@code Screen}, so
 * widgets, focus, narration and rendering order are vanilla. It forwards events to the controller.
 */
public final class HostScreen extends Screen {
  private final YarnBackend backend;
  private final ScreenController controller;
  private final NativeScreen host = new Host();

  HostScreen(YarnBackend backend, ScreenController controller) {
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
      addDrawableChild((ClickableWidget) widget.handle());
    }

    @Override
    public void removeWidget(NativeWidget widget) {
      HostScreen.this.remove((ClickableWidget) widget.handle());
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
      clearAndInit();
    }

    @Override
    public void close() {
      HostScreen.this.close();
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
  public void close() {
    Object nativeParent = controller.nativeParent();
    if (nativeParent != null && client != null) {
      client.setScreen((Screen) nativeParent);
      return;
    }
    ScreenController parent = controller.parent();
    if (parent != null && client != null) {
      client.setScreen(new HostScreen(backend, parent));
    } else {
      super.close();
    }
  }

  @Override
  public boolean shouldPause() {
    return controller.pausesGame();
  }

  @Override
  public boolean shouldCloseOnEsc() {
    return controller.closesOnEscape();
  }

  // ------------------------------------------------------------ rendering

  @Override
  public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
    GuiBackground mode = controller.background();
    if (mode == GuiBackground.DEFAULT) {
      super.renderBackground(context, mouseX, mouseY, delta);
    } else if (mode == GuiBackground.TRANSPARENT) {
      context.fillGradient(0, 0, width, height, -1072689136, -804253680);
    }
    controller.renderBackground(new YarnRenderer(backend, context), mouseX, mouseY, delta);
  }

  @Override
  public void render(DrawContext context, int mouseX, int mouseY, float delta) {
    super.render(context, mouseX, mouseY, delta);
    controller.render(new YarnRenderer(backend, context), mouseX, mouseY, delta);
  }

  // ------------------------------------------------------------ input
  // Vanilla widgets get the event first, so a focused text field keeps typed keys.

  @Override
  public boolean keyPressed(KeyInput input) {
    return super.keyPressed(input) || controller.keyPressed(input.key(), input.scancode(), input.modifiers());
  }

  @Override
  public boolean keyReleased(KeyInput input) {
    return super.keyReleased(input) || controller.keyReleased(input.key(), input.scancode(), input.modifiers());
  }

  @Override
  public boolean charTyped(CharInput input) {
    return super.charTyped(input) || controller.charTyped(input.codepoint(), input.modifiers());
  }

  @Override
  public boolean mouseClicked(Click click, boolean doubled) {
    return super.mouseClicked(click, doubled) || controller.mouseClicked(click.x(), click.y(), click.button());
  }

  @Override
  public boolean mouseReleased(Click click) {
    return super.mouseReleased(click) || controller.mouseReleased(click.x(), click.y(), click.button());
  }

  @Override
  public boolean mouseDragged(Click click, double dx, double dy) {
    return super.mouseDragged(click, dx, dy) || controller.mouseDragged(click.x(), click.y(), click.button(), dx, dy);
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
