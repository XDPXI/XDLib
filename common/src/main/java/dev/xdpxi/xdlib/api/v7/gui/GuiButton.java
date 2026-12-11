package dev.xdpxi.xdlib.api.v7.gui;

import dev.xdpxi.xdlib.api.v7.gui.spi.GuiBackend;
import dev.xdpxi.xdlib.api.v7.gui.spi.NativeWidget;
import java.util.function.Consumer;

/**
 * A native Minecraft button ({@code Button} / {@code ButtonWidget}). It has vanilla textures, hover
 * and disabled states, narration and click sound.
 *
 * <pre>{@code
 * GuiButton b = Gui.button().text(GuiText.literal("Click me")).position(20, 20).size(100, 20)
 *     .onClick(btn -> System.out.println("clicked")).build();
 * }</pre>
 */
public class GuiButton extends GuiComponent {
  private GuiText text = GuiText.empty();
  private Consumer<GuiButton> onClick;

  GuiButton() {
    setSize(150, 20);
  }

  public GuiText text() {
    return text;
  }

  public void setText(GuiText text) {
    this.text = text == null ? GuiText.empty() : text;
    sync();
  }

  public void setOnClick(Consumer<GuiButton> onClick) {
    this.onClick = onClick;
  }

  /** Runs the click handler as if the player had clicked. */
  public void press() {
    if (onClick != null && isEffectivelyActive()) {
      onClick.accept(this);
    }
  }

  @Override
  protected NativeWidget createNative(GuiBackend backend) {
    return backend.createButton(text, absX(), absY(), width(), height(), this::press);
  }

  @Override
  protected void onSync(NativeWidget widget) {
    widget.setMessage(text);
  }

  /** Builder for buttons. */
  public static class Builder extends GuiComponent.Builder<Builder, GuiButton> {
    Builder(GuiButton b) {
      super(b);
    }

    @Override
    protected Builder self() {
      return this;
    }

    public Builder text(GuiText text) {
      component.text = text == null ? GuiText.empty() : text;
      return this;
    }

    public Builder text(String text) {
      return text(GuiText.literal(text));
    }

    public Builder onClick(Consumer<GuiButton> handler) {
      component.onClick = handler;
      return this;
    }
  }
}
