package dev.xdpxi.xdlib.api.v7.gui;

import dev.xdpxi.xdlib.api.v7.gui.spi.GuiBackend;
import dev.xdpxi.xdlib.api.v7.gui.spi.NativeScreen;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * A group of components. Children are positioned relative to the container. Hiding or disabling the
 * container hides or disables every child. Containers nest.
 */
public class GuiContainer extends GuiComponent {
  private final List<GuiComponent> children = new ArrayList<>();
  private int background;
  private int border;

  /** A container with no bounds. Use {@link Gui#container()} to configure it. */
  public GuiContainer() {}

  // ------------------------------------------------------------ children

  /** Adds children. They render and receive input in the order added. */
  public GuiContainer add(GuiComponent... components) {
    for (GuiComponent c : components) {
      Objects.requireNonNull(c, "component");
      if (c.parent() != null || c.screen() != null) {
        throw new IllegalArgumentException("Component already has a parent: " + c.id());
      }
      children.add(c);
      c.attach(screen(), this);
      GuiScreen s = screen();
      if (s != null) {
        s.componentAdded(c);
      }
    }
    return this;
  }

  public boolean remove(GuiComponent component) {
    if (!children.remove(component)) {
      return false;
    }
    GuiScreen s = screen();
    if (s != null) {
      s.componentRemoving(component);
    }
    component.detach();
    return true;
  }

  public void clear() {
    for (GuiComponent c : new ArrayList<>(children)) {
      remove(c);
    }
  }

  public List<GuiComponent> children() {
    return Collections.unmodifiableList(children);
  }

  /** Finds a descendant by id. */
  public GuiComponent find(String id) {
    for (GuiComponent c : children) {
      if (c.id().equals(id)) {
        return c;
      }
      if (c instanceof GuiContainer) {
        GuiComponent found = ((GuiContainer) c).find(id);
        if (found != null) {
          return found;
        }
      }
    }
    return null;
  }

  // ------------------------------------------------------------ geometry

  /** Screen X where children coordinates start. */
  protected int childOriginX() {
    return absX();
  }

  /** Screen Y where children coordinates start. */
  protected int childOriginY() {
    return absY();
  }

  /** Lets a subclass hide a child that a clipped native widget cannot show. */
  protected boolean isChildShown(GuiComponent child) {
    return true;
  }

  /** Fills the container rectangle with a colour (ARGB). 0 draws nothing. */
  public void setBackground(int argb) {
    this.background = argb;
  }

  /** Draws a border around the container rectangle (ARGB). 0 draws nothing. */
  public void setBorder(int argb) {
    this.border = argb;
  }

  // ------------------------------------------------------------ layout

  /** Stacks the children top to bottom, starting at (0,0), with {@code gap} pixels between. */
  public GuiContainer stackVertical(int gap) {
    int cy = 0;
    for (GuiComponent c : children) {
      c.setPosition(0, cy);
      cy += c.height() + gap;
    }
    return this;
  }

  /** Stacks the children left to right, starting at (0,0), with {@code gap} pixels between. */
  public GuiContainer stackHorizontal(int gap) {
    int cx = 0;
    for (GuiComponent c : children) {
      c.setPosition(cx, 0);
      cx += c.width() + gap;
    }
    return this;
  }

  /** Places children in a grid with fixed cells, row by row. */
  public GuiContainer grid(int columns, int cellWidth, int cellHeight, int gapX, int gapY) {
    int i = 0;
    for (GuiComponent c : children) {
      int col = i % columns;
      int row = i / columns;
      c.setPosition(col * (cellWidth + gapX), row * (cellHeight + gapY));
      i++;
    }
    return this;
  }

  /** Resizes the container to the bounding box of its children. */
  public GuiContainer fitToChildren() {
    int w = 0;
    int h = 0;
    for (GuiComponent c : children) {
      w = Math.max(w, c.x() + c.width());
      h = Math.max(h, c.y() + c.height());
    }
    setSize(w, h);
    return this;
  }

  // ------------------------------------------------------------ lifecycle

  @Override
  void attach(GuiScreen screen, GuiContainer parent) {
    super.attach(screen, parent);
    for (GuiComponent c : children) {
      c.attach(screen, this);
    }
  }

  @Override
  void detach() {
    for (GuiComponent c : children) {
      c.detach();
    }
    super.detach();
  }

  @Override
  void buildNative(GuiBackend backend, NativeScreen host) {
    super.buildNative(backend, host);
    for (GuiComponent c : children) {
      c.buildNative(backend, host);
    }
  }

  @Override
  void releaseNative(NativeScreen host) {
    for (GuiComponent c : children) {
      c.releaseNative(host);
    }
    super.releaseNative(host);
  }

  @Override
  public void sync() {
    super.sync();
    for (GuiComponent c : children) {
      c.sync();
    }
  }

  // ------------------------------------------------------------ events

  @Override
  protected void tick() {
    for (GuiComponent c : children) {
      c.tick();
    }
  }

  @Override
  protected void render(GuiRenderer renderer, int mouseX, int mouseY, float partialTick) {
    if (background != 0) {
      renderer.fill(absX(), absY(), absX() + width(), absY() + height(), background);
    }
    if (border != 0) {
      renderer.border(absX(), absY(), width(), height(), border);
    }
    renderChildren(renderer, mouseX, mouseY, partialTick);
  }

  /** Renders visible children in order. */
  protected void renderChildren(GuiRenderer renderer, int mouseX, int mouseY, float partialTick) {
    for (GuiComponent c : children) {
      if (c.isEffectivelyVisible()) {
        c.render(renderer, mouseX, mouseY, partialTick);
      }
    }
  }

  private interface Dispatch {
    boolean call(GuiComponent c);
  }

  private boolean forward(Dispatch d) {
    for (int i = children.size() - 1; i >= 0; i--) {
      GuiComponent c = children.get(i);
      if (c.isEffectivelyVisible() && c.isEffectivelyActive() && d.call(c)) {
        return true;
      }
    }
    return false;
  }

  @Override
  protected boolean mouseClicked(double x, double y, int button) {
    return forward(c -> c.mouseClicked(x, y, button));
  }

  @Override
  protected boolean mouseReleased(double x, double y, int button) {
    return forward(c -> c.mouseReleased(x, y, button));
  }

  @Override
  protected boolean mouseDragged(double x, double y, int button, double dx, double dy) {
    return forward(c -> c.mouseDragged(x, y, button, dx, dy));
  }

  @Override
  protected boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
    return forward(c -> c.mouseScrolled(x, y, horizontal, vertical));
  }

  @Override
  protected boolean keyPressed(int key, int scancode, int modifiers) {
    return forward(c -> c.keyPressed(key, scancode, modifiers));
  }

  @Override
  protected boolean keyReleased(int key, int scancode, int modifiers) {
    return forward(c -> c.keyReleased(key, scancode, modifiers));
  }

  @Override
  protected boolean charTyped(int codePoint, int modifiers) {
    return forward(c -> c.charTyped(codePoint, modifiers));
  }

  /** Builder for containers. */
  public static class Builder extends GuiComponent.Builder<Builder, GuiContainer> {
    Builder(GuiContainer c) {
      super(c);
    }

    @Override
    protected Builder self() {
      return this;
    }

    public Builder background(int argb) {
      component.setBackground(argb);
      return this;
    }

    public Builder border(int argb) {
      component.setBorder(argb);
      return this;
    }

    public Builder add(GuiComponent... children) {
      component.add(children);
      return this;
    }
  }
}
