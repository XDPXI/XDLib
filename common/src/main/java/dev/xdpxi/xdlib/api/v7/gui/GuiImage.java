package dev.xdpxi.xdlib.api.v7.gui;

/** Draws a texture or a GUI atlas sprite. */
public class GuiImage extends GuiComponent {
  private GuiId texture;
  private boolean sprite;
  private float u;
  private float v;
  private int regionWidth;
  private int regionHeight;
  private int textureWidth = 256;
  private int textureHeight = 256;
  private int tint = GuiColor.WHITE;

  GuiImage() {}

  public void setTint(int argb) {
    this.tint = argb;
  }

  public void setTexture(GuiId texture) {
    this.texture = texture;
    this.sprite = false;
  }

  @Override
  protected void render(GuiRenderer r, int mouseX, int mouseY, float partialTick) {
    if (texture == null) {
      return;
    }
    if (sprite) {
      r.sprite(texture, absX(), absY(), width(), height());
    } else {
      int rw = regionWidth == 0 ? textureWidth : regionWidth;
      int rh = regionHeight == 0 ? textureHeight : regionHeight;
      r.texture(
          texture,
          absX(),
          absY(),
          width(),
          height(),
          u,
          v,
          rw,
          rh,
          textureWidth,
          textureHeight,
          tint);
    }
  }

  /** Builder for images. */
  public static class Builder extends GuiComponent.Builder<Builder, GuiImage> {
    Builder(GuiImage i) {
      super(i);
    }

    @Override
    protected Builder self() {
      return this;
    }

    /** A whole texture file, for example {@code minecraft:textures/gui/demo_background.png}. */
    public Builder texture(GuiId texture, int textureWidth, int textureHeight) {
      component.texture = texture;
      component.sprite = false;
      component.textureWidth = textureWidth;
      component.textureHeight = textureHeight;
      return this;
    }

    /** Selects the region to draw, in texels. */
    public Builder region(float u, float v, int width, int height) {
      component.u = u;
      component.v = v;
      component.regionWidth = width;
      component.regionHeight = height;
      return this;
    }

    /** A sprite from the GUI atlas, for example {@code minecraft:widget/button}. */
    public Builder sprite(GuiId sprite) {
      component.texture = sprite;
      component.sprite = true;
      return this;
    }

    public Builder tint(int argb) {
      component.tint = argb;
      return this;
    }
  }
}
