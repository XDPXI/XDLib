package dev.xdpxi.xdlib.api.v7.gui;

/** Draws an item or block icon, optionally scaled. */
public class GuiItem extends GuiComponent {
  private String itemId = "minecraft:air";
  private float scale = 1f;

  GuiItem() {
    setSize(16, 16);
  }

  public void setItem(String itemId) {
    this.itemId = itemId;
  }

  @Override
  protected void render(GuiRenderer r, int mouseX, int mouseY, float partialTick) {
    if (scale == 1f) {
      r.item(itemId, absX(), absY());
    } else {
      r.push();
      r.translate(absX(), absY());
      r.scale(scale, scale);
      r.item(itemId, 0, 0);
      r.pop();
    }
  }

  /** Builder for item icons. */
  public static class Builder extends GuiComponent.Builder<Builder, GuiItem> {
    Builder(GuiItem i) {
      super(i);
    }

    @Override
    protected Builder self() {
      return this;
    }

    /** Registry id such as {@code minecraft:diamond_sword}. */
    public Builder item(String itemId) {
      component.itemId = itemId;
      return this;
    }

    /** Scale factor, 1 is 16x16 pixels. The component size follows the scale. */
    public Builder scale(float scale) {
      component.scale = scale;
      component.setSize(Math.round(16 * scale), Math.round(16 * scale));
      return this;
    }
  }
}
