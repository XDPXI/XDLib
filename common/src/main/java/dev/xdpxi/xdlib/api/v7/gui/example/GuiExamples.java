package dev.xdpxi.xdlib.api.v7.gui.example;

import dev.xdpxi.xdlib.api.v7.gui.Gui;
import dev.xdpxi.xdlib.api.v7.gui.GuiBackground;
import dev.xdpxi.xdlib.api.v7.gui.GuiButton;
import dev.xdpxi.xdlib.api.v7.gui.GuiColor;
import dev.xdpxi.xdlib.api.v7.gui.GuiContainer;
import dev.xdpxi.xdlib.api.v7.gui.GuiCustom;
import dev.xdpxi.xdlib.api.v7.gui.GuiFeature;
import dev.xdpxi.xdlib.api.v7.gui.GuiId;
import dev.xdpxi.xdlib.api.v7.gui.GuiItem;
import dev.xdpxi.xdlib.api.v7.gui.GuiLabel;
import dev.xdpxi.xdlib.api.v7.gui.GuiScreen;
import dev.xdpxi.xdlib.api.v7.gui.GuiScrollPanel;
import dev.xdpxi.xdlib.api.v7.gui.GuiText;
import dev.xdpxi.xdlib.api.v7.gui.GuiTextField;
import dev.xdpxi.xdlib.api.v7.gui.Hud;
import dev.xdpxi.xdlib.api.v7.gui.OverlayAnchor;
import dev.xdpxi.xdlib.api.v7.gui.OverlayLayer;

/**
 * Copy and paste examples for the GUI API. Every method builds real components, so they double as a
 * manual test. Start the game with {@code -Dxdlib.gui.demo=hud} to see the HUD overlays, or {@code
 * -Dxdlib.gui.demo=screen} to also open {@link #demoScreen()} once after joining a world.
 */
public final class GuiExamples {
  private GuiExamples() {}

  /**
   * A screen with a label, a button, a text field, a scroll list, an item, an image and custom
   * drawing.
   */
  public static GuiScreen demoScreen() {
    GuiScreen screen =
        Gui.createScreen()
            .title(GuiText.literal("XDLib GUI demo"))
            .background(GuiBackground.DEFAULT)
            .build();

    GuiLabel title =
        Gui.label()
            .id("title")
            .text(GuiText.literal("XDLib GUI demo").bold())
            .color(GuiColor.WHITE)
            .build();
    GuiLabel status = Gui.label().id("status").text("Press a button").color(GuiColor.GRAY).build();

    GuiTextField name =
        Gui.textField()
            .id("name")
            .hint(GuiText.literal("Type a name"))
            .maxLength(24)
            .size(150, 20)
            .onChange(text -> status.setText(GuiText.literal("Name: " + text)))
            .onSubmit(text -> status.setText(GuiText.literal("Submitted: " + text)))
            .build();

    GuiButton hello =
        Gui.button()
            .id("hello")
            .text("Say hello")
            .size(150, 20)
            .tooltip(GuiText.literal("A native button with a native tooltip"))
            .onClick(b -> status.setText(GuiText.literal("Hello " + name.text() + "!")))
            .build();

    GuiButton close =
        Gui.button()
            .id("close")
            .text(GuiText.translatable("gui.done"))
            .size(150, 20)
            .onClick(b -> screen.close())
            .build();

    GuiScrollPanel list =
        Gui.scrollPanel()
            .id("list")
            .size(150, 60)
            .background(0x80000000)
            .border(GuiColor.GRAY)
            .build();
    for (int i = 0; i < 8; i++) {
      final int n = i + 1;
      list.add(
          Gui.button()
              .text("Entry " + n)
              .position(0, i * 22)
              .size(138, 20)
              .onClick(b -> status.setText(GuiText.literal("Picked entry " + n)))
              .build());
    }

    GuiItem diamond = Gui.item().item("minecraft:diamond").scale(2f).build();

    GuiCustom custom =
        Gui.custom()
            .size(150, 14)
            .onRender((self, r, mx, my, pt) -> {
              r.box(
                  self.absX(), self.absY(), self.width(), self.height(), 0xFF202020, GuiColor.GRAY);
              int w = (int) ((self.width() - 2) * ((System.currentTimeMillis() % 2000) / 2000.0));
              r.fill(
                  self.absX() + 1,
                  self.absY() + 1,
                  self.absX() + 1 + w,
                  self.absY() + self.height() - 1,
                  GuiColor.GREEN);
            })
            .build();

    GuiContainer column = Gui.container().id("column").size(150, 150).build();
    column.add(name, hello, list, custom, close);

    screen.add(title, status, column, diamond);
    screen.onLayout((s, w, h) -> {
      int cx = w / 2;
      title.setBounds(cx - 75, 12, 150, 9);
      status.setBounds(cx - 75, 26, 150, 9);
      name.setPosition(0, 0);
      hello.setPosition(0, 24);
      list.setPosition(0, 50);
      custom.setPosition(0, 116);
      close.setPosition(0, 136);
      column.setPosition(cx - 75, 44);
      diamond.setPosition(cx + 90, 44);
    });
    return screen;
  }

  /** Registers three overlays: a text readout, a status indicator and a heart sprite. */
  public static void registerHud() {
    if (Hud.isRegistered("xdlib:demo/text")) {
      return;
    }
    Hud.text("xdlib:demo/text")
        .text(() -> GuiText.literal("XDLib HUD " + (System.currentTimeMillis() / 1000 % 60) + "s"))
        .anchor(OverlayAnchor.TOP_RIGHT)
        .offset(-6, 6)
        .background(0x80000000)
        .layer(OverlayLayer.DEFAULT)
        .register();

    Hud.indicator("xdlib:demo/status")
        .label(() ->
            GuiText.literal(
                Gui.supports(GuiFeature.NATIVE_TOOLTIPS) ? "native tooltips" : "drawn tooltips"))
        .status(
            () -> (System.currentTimeMillis() / 500) % 2 == 0 ? GuiColor.GREEN : GuiColor.DARK_GRAY)
        .icon("minecraft:clock")
        .anchor(OverlayAnchor.BOTTOM_LEFT)
        .offset(6, -6)
        .register();

    Hud.texture("xdlib:demo/heart")
        .sprite(GuiId.of("minecraft:hud/heart/full"))
        .size(9, 9)
        .anchor(OverlayAnchor.TOP_LEFT)
        .offset(6, 6)
        .layer(OverlayLayer.FOREGROUND)
        .register();
  }

  /** Reads the {@code xdlib.gui.demo} system property and installs what it asks for. */
  public static void installFromSystemProperty() {
    String mode = System.getProperty("xdlib.gui.demo", "");
    if (mode.isEmpty()) {
      return;
    }
    registerHud();
    if (mode.equals("screen") && !Hud.isRegistered("xdlib:demo/open")) {
      // Overlays only draw in a world, so the first frame there opens the screen exactly once.
      boolean[] opened = {false};
      Hud.overlay("xdlib:demo/open")
          .render((r, ctx) -> {
            if (!opened[0]) {
              opened[0] = true;
              Gui.open(demoScreen());
              Hud.unregister("xdlib:demo/open");
            }
          })
          .register();
    }
  }
}
