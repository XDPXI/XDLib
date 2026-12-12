package dev.xdpxi.xdlib.api.v7.gui.backend;

import dev.xdpxi.xdlib.api.v7.gui.GuiBackground;
import dev.xdpxi.xdlib.api.v7.gui.spi.NativeScreen;
import dev.xdpxi.xdlib.api.v7.gui.spi.NativeWidget;
import dev.xdpxi.xdlib.api.v7.gui.spi.ScreenController;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.gui.GuiScreen;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

/**
 * The real Minecraft screen that hosts a {@code GuiScreen} of the GUI API. It extends the vanilla
 * {@code GuiScreen}. Minecraft 1.7.10 has no widget tree, so this class keeps its own list of
 * widgets, draws them and forwards input to them. It forwards events to the controller after the
 * widgets.
 */
public final class HostScreen extends GuiScreen {
  private final LegacyBackend backend;
  private final ScreenController controller;
  private final NativeScreen host = new Host();
  private final List<LegacyWidget> widgets = new ArrayList<>();
  private int lastMouseX;
  private int lastMouseY;

  HostScreen(LegacyBackend backend, ScreenController controller) {
    this.backend = backend;
    this.controller = controller;
  }

  public ScreenController controller() {
    return controller;
  }

  /** The title of the controller as plain text. */
  public String titleString() {
    return backend.toText(controller.title()).getUnformattedText();
  }

  private final class Host implements NativeScreen {
    @Override
    public Object handle() {
      return HostScreen.this;
    }

    @Override
    public void addWidget(NativeWidget widget) {
      widgets.add((LegacyWidget) widget);
    }

    @Override
    public void removeWidget(NativeWidget widget) {
      widgets.remove(widget);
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
      initGui();
    }

    @Override
    public void close() {
      HostScreen.this.close();
    }
  }

  @Override
  public void initGui() {
    widgets.clear();
    controller.init(host, width, height);
  }

  @Override
  public void updateScreen() {
    super.updateScreen();
    for (LegacyWidget widget : widgets) {
      widget.tick();
    }
    controller.tick();
  }

  @Override
  public void onGuiClosed() {
    super.onGuiClosed();
    controller.removed();
  }

  /** Closes this screen and opens its parent, if it has one. */
  public void close() {
    Object nativeParent = controller.nativeParent();
    if (nativeParent != null) {
      mc.displayGuiScreen((GuiScreen) nativeParent);
      return;
    }
    ScreenController parent = controller.parent();
    if (parent != null) {
      mc.displayGuiScreen(new HostScreen(backend, parent));
    } else {
      mc.displayGuiScreen(null);
    }
  }

  @Override
  public boolean doesGuiPauseGame() {
    return controller.pausesGame();
  }

  // ------------------------------------------------------------ rendering

  @Override
  public void drawScreen(int mouseX, int mouseY, float partialTicks) {
    LegacyRenderer renderer = new LegacyRenderer(backend);
    GuiBackground mode = controller.background();
    if (mode == GuiBackground.DEFAULT) {
      drawDefaultBackground();
    } else if (mode == GuiBackground.TRANSPARENT) {
      renderer.gradient(0, 0, width, height, -1072689136, -804253680);
    }
    controller.renderBackground(renderer, mouseX, mouseY, partialTicks);

    for (LegacyWidget widget : widgets) {
      widget.draw(mc, mouseX, mouseY, partialTicks);
    }
    // The last widget under the mouse that has a tooltip draws it on top of the others.
    for (int i = widgets.size() - 1; i >= 0; i--) {
      LegacyWidget widget = widgets.get(i);
      if (widget.visible && widget.hovered && widget.tooltip != null) {
        renderer.tooltip(Collections.singletonList(widget.tooltip), mouseX, mouseY);
        break;
      }
    }

    controller.render(renderer, mouseX, mouseY, partialTicks);
  }

  // ------------------------------------------------------------ input
  // Widgets get the event first, so a focused text field keeps typed keys.

  @Override
  protected void keyTyped(char typedChar, int keyCode) {
    boolean handled = false;
    for (LegacyWidget widget : widgets) {
      if (widget.keyTyped(typedChar, keyCode)) {
        handled = true;
      }
    }
    int mods = LegacyKeys.modifiers();
    if (!handled) {
      handled = controller.keyPressed(LegacyKeys.toGlfw(keyCode), keyCode, mods);
    }
    if (!handled && typedChar >= ' ' && typedChar != 127) {
      handled = controller.charTyped(typedChar, mods);
    }
    if (!handled && keyCode == Keyboard.KEY_ESCAPE && controller.closesOnEscape()) {
      close();
    }
  }

  @Override
  public void handleKeyboardInput() {
    if (!Keyboard.getEventKeyState()) {
      controller.keyReleased(
          LegacyKeys.toGlfw(Keyboard.getEventKey()), Keyboard.getEventKey(), LegacyKeys.modifiers());
    }
    super.handleKeyboardInput();
  }

  @Override
  protected void mouseClicked(int mouseX, int mouseY, int mouseButton) {
    boolean handled = false;
    for (int i = widgets.size() - 1; i >= 0 && !handled; i--) {
      handled = widgets.get(i).mouseClicked(mc, mouseX, mouseY, mouseButton);
    }
    if (!handled) {
      controller.mouseClicked(mouseX, mouseY, mouseButton);
    }
  }

  // Minecraft 1.7.10 reports a button release and a mouse move with the same method. State -1 is a move.
  @Override
  protected void mouseMovedOrUp(int mouseX, int mouseY, int state) {
    if (state != -1) {
      controller.mouseReleased(mouseX, mouseY, state);
    }
  }

  /** Draws a vanilla tooltip. Minecraft 1.7.10 has this method only as a protected one. */
  void drawTooltip(List<String> lines, int x, int y) {
    drawHoveringText(lines, x, y, mc.fontRenderer);
  }

  @Override
  protected void mouseClickMove(int mouseX, int mouseY, int button, long timeSinceLastClick) {
    controller.mouseDragged(mouseX, mouseY, button, mouseX - lastMouseX, mouseY - lastMouseY);
    lastMouseX = mouseX;
    lastMouseY = mouseY;
  }

  @Override
  public void handleMouseInput() {
    int x = Mouse.getEventX() * width / mc.displayWidth;
    int y = height - Mouse.getEventY() * height / mc.displayHeight - 1;
    int wheel = Mouse.getEventDWheel();
    if (wheel != 0) {
      controller.mouseScrolled(x, y, 0.0, wheel > 0 ? 1.0 : -1.0);
    } else if (Mouse.getEventButton() == -1) {
      controller.mouseMoved(x, y);
    }
    if (Mouse.getEventButton() != -1) {
      lastMouseX = x;
      lastMouseY = y;
    }
    super.handleMouseInput();
  }
}
