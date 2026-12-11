package dev.xdpxi.xdlib.api.v7.gui;

import java.util.function.Supplier;

/** A line or block of text drawn with Minecraft's font. */
public class GuiLabel extends GuiComponent {
  /** Horizontal alignment relative to the label rectangle. */
  public enum Align {
    LEFT,
    CENTER,
    RIGHT
  }

  private GuiText text = GuiText.empty();
  private Supplier<GuiText> textSupplier;
  private int color = GuiColor.WHITE;
  private boolean shadow = true;
  private Align align = Align.LEFT;
  private boolean wrap;

  GuiLabel() {
    setSize(0, 9);
  }

  public GuiText text() {
    return textSupplier != null ? textSupplier.get() : text;
  }

  public void setText(GuiText text) {
    this.text = text == null ? GuiText.empty() : text;
    this.textSupplier = null;
  }

  /** Makes the text dynamic: the supplier runs every frame. */
  public void setTextSupplier(Supplier<GuiText> supplier) {
    this.textSupplier = supplier;
  }

  public void setColor(int argb) {
    this.color = argb;
  }

  public void setShadow(boolean shadow) {
    this.shadow = shadow;
  }

  public void setAlign(Align align) {
    this.align = align;
  }

  @Override
  protected void render(GuiRenderer r, int mouseX, int mouseY, float partialTick) {
    GuiText t = text();
    int x = absX();
    int w = width();
    if (wrap && w > 0) {
      int ax = align == Align.CENTER ? x + w / 2 : align == Align.RIGHT ? x + w : x;
      if (align == Align.LEFT) {
        r.wrappedText(t, ax, absY(), w, color, shadow);
      } else {
        r.wrappedText(t, x, absY(), w, color, shadow);
      }
      return;
    }
    switch (align) {
      case CENTER:
        r.centeredText(t, x + w / 2, absY(), color, shadow);
        break;
      case RIGHT:
        r.rightText(t, x + w, absY(), color, shadow);
        break;
      default:
        r.text(t, x, absY(), color, shadow);
    }
  }

  /** Builder for labels. */
  public static class Builder extends GuiComponent.Builder<Builder, GuiLabel> {
    Builder(GuiLabel l) {
      super(l);
    }

    @Override
    protected Builder self() {
      return this;
    }

    public Builder text(GuiText text) {
      component.setText(text);
      return this;
    }

    public Builder text(String text) {
      return text(GuiText.literal(text));
    }

    /** Text read every frame, for live values. */
    public Builder text(Supplier<GuiText> supplier) {
      component.setTextSupplier(supplier);
      return this;
    }

    public Builder color(int argb) {
      component.color = argb;
      return this;
    }

    public Builder shadow(boolean shadow) {
      component.shadow = shadow;
      return this;
    }

    public Builder align(Align align) {
      component.align = align;
      return this;
    }

    /** Breaks the text into lines no wider than the label width. */
    public Builder wrap(boolean wrap) {
      component.wrap = wrap;
      return this;
    }
  }
}
