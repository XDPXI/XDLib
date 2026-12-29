package dev.xdpxi.xdlib.api.v7.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class GuiScreenTest {
  private FakeBackend backend;

  @BeforeEach
  void install() {
    backend = new FakeBackend();
    Gui.setBackend(backend);
  }

  @AfterEach
  void uninstall() {
    Gui.setBackend(null);
  }

  @Test
  void openCreatesNativeWidgetsWithBounds() {
    GuiScreen screen = Gui.createScreen().title("Example").build();
    GuiButton button = Gui.button().text("Click").position(20, 30).size(100, 20).build();
    screen.add(button);

    Gui.open(screen);

    assertSame(screen, Gui.current());
    assertNotNull(button.nativeWidget());
    FakeBackend.FakeWidget w = (FakeBackend.FakeWidget) button.nativeWidget();
    assertEquals(20, w.x);
    assertEquals(30, w.y);
    assertEquals(100, w.width);
    assertEquals(20, w.height);
    assertEquals("Click", w.message.plain());
  }

  @Test
  void clickRunsHandlerOnlyWhileActive() {
    AtomicInteger clicks = new AtomicInteger();
    GuiButton button = Gui.button().text("x").onClick(b -> clicks.incrementAndGet()).build();
    GuiScreen screen = Gui.createScreen().build();
    screen.add(button);
    Gui.open(screen);

    ((FakeBackend.FakeWidget) button.nativeWidget()).onPress.run();
    assertEquals(1, clicks.get());

    button.disable();
    ((FakeBackend.FakeWidget) button.nativeWidget()).onPress.run();
    assertEquals(1, clicks.get());
    assertFalse(((FakeBackend.FakeWidget) button.nativeWidget()).active);
  }

  @Test
  void visibilityCascadesFromContainer() {
    GuiButton inner = Gui.button().text("in").build();
    GuiContainer group = Gui.container().position(10, 10).size(100, 100).add(inner).build();
    GuiScreen screen = Gui.createScreen().build();
    screen.add(group);
    Gui.open(screen);

    FakeBackend.FakeWidget w = (FakeBackend.FakeWidget) inner.nativeWidget();
    assertTrue(w.visible);
    group.hide();
    assertFalse(w.visible);
    group.show();
    assertTrue(w.visible);
  }

  @Test
  void childPositionIsRelativeToContainer() {
    GuiButton inner = Gui.button().position(5, 7).size(10, 10).build();
    GuiContainer group = Gui.container().position(40, 50).size(100, 100).add(inner).build();
    GuiScreen screen = Gui.createScreen().build();
    screen.add(group);
    Gui.open(screen);

    FakeBackend.FakeWidget w = (FakeBackend.FakeWidget) inner.nativeWidget();
    assertEquals(45, w.x);
    assertEquals(57, w.y);
    group.setPosition(0, 0);
    assertEquals(5, w.x);
  }

  @Test
  void visibleWhenConditionIsEvaluated() {
    boolean[] flag = {false};
    GuiButton b = Gui.button().visibleWhen(() -> flag[0]).build();
    GuiScreen screen = Gui.createScreen().build();
    screen.add(b);
    Gui.open(screen);
    FakeBackend.FakeWidget w = (FakeBackend.FakeWidget) b.nativeWidget();
    assertFalse(w.visible);

    flag[0] = true;
    screen.render(new NullRenderer(), 0, 0, 0f);
    assertTrue(w.visible);
  }

  @Test
  void componentsAddedWhileOpenGetNativeWidgets() {
    GuiScreen screen = Gui.createScreen().build();
    Gui.open(screen);
    GuiButton late = Gui.button().text("late").build();
    screen.add(late);
    assertNotNull(late.nativeWidget());
    screen.remove(late);
    assertNull(late.nativeWidget());
    assertTrue(backend.screen.widgets.isEmpty());
  }

  @Test
  void resizeRebuildsWidgetsAndCallsLayout() {
    AtomicInteger layouts = new AtomicInteger();
    AtomicReference<int[]> size = new AtomicReference<>();
    GuiButton b = Gui.button().build();
    GuiScreen screen =
        Gui.createScreen()
            .build()
            .onLayout((s, w, h) -> {
              layouts.incrementAndGet();
              size.set(new int[] {w, h});
              b.setPosition(w / 2 - 50, h / 2);
            });
    screen.add(b);
    Gui.open(screen);
    assertEquals(1, layouts.get());

    backend.screen.width = 640;
    backend.screen.height = 480;
    screen.rebuild();

    assertEquals(2, layouts.get());
    assertEquals(640, size.get()[0]);
    assertEquals(270, ((FakeBackend.FakeWidget) b.nativeWidget()).x);
    assertEquals(1, backend.screen.widgets.size());
  }

  @Test
  void onInitRunsOnceAndResizeHandlerOnRebuild() {
    AtomicInteger init = new AtomicInteger();
    AtomicInteger resize = new AtomicInteger();
    GuiScreen screen =
        Gui.createScreen()
            .build()
            .onInit(s -> init.incrementAndGet())
            .onResize((w, h) -> resize.incrementAndGet());
    Gui.open(screen);
    screen.rebuild();
    screen.rebuild();
    assertEquals(1, init.get());
    assertEquals(2, resize.get());
  }

  @Test
  void closeCallsCloseHandlerAndClearsNative() {
    AtomicInteger closed = new AtomicInteger();
    GuiButton b = Gui.button().build();
    GuiScreen screen = Gui.createScreen().build().onClose(s -> closed.incrementAndGet());
    screen.add(b);
    Gui.open(screen);
    assertTrue(screen.isOpen());

    Gui.close();

    assertEquals(1, closed.get());
    assertFalse(screen.isOpen());
    assertNull(b.nativeWidget());
    assertNull(Gui.current());
  }

  @Test
  void textFieldReportsChangesAndSubmitsOnEnter() {
    AtomicReference<String> changed = new AtomicReference<>();
    AtomicReference<String> submitted = new AtomicReference<>();
    GuiTextField field =
        Gui.textField()
            .hint("Name")
            .maxLength(10)
            .onChange(changed::set)
            .onSubmit(submitted::set)
            .build();
    GuiScreen screen = Gui.createScreen().build();
    screen.add(field);
    Gui.open(screen);

    FakeBackend.FakeField f = (FakeBackend.FakeField) field.nativeWidget();
    assertEquals(10, f.maxLength);
    assertEquals("Name", f.hint.plain());
    f.setText("abc");
    assertEquals("abc", changed.get());
    assertEquals("abc", field.text());

    assertFalse(screen.keyPressed(257, 0, 0));
    f.focused = true;
    assertTrue(screen.keyPressed(257, 0, 0));
    assertEquals("abc", submitted.get());
  }

  @Test
  void textFieldFilterRejectsInput() {
    GuiTextField field = Gui.textField().filter(s -> s.matches("[0-9]*")).build();
    GuiScreen screen = Gui.createScreen().build();
    screen.add(field);
    Gui.open(screen);
    FakeBackend.FakeField f = (FakeBackend.FakeField) field.nativeWidget();
    f.setText("12");
    f.setText("1a");
    assertEquals("12", field.text());
  }

  @Test
  void textFieldKeepsTextAcrossRebuild() {
    GuiTextField field = Gui.textField().build();
    GuiScreen screen = Gui.createScreen().build();
    screen.add(field);
    Gui.open(screen);
    ((FakeBackend.FakeField) field.nativeWidget()).setText("kept");
    screen.rebuild();
    assertEquals("kept", field.text());
  }

  @Test
  void eventHandlersCanConsumeInput() {
    GuiScreen screen = Gui.createScreen().build();
    AtomicInteger calls = new AtomicInteger();
    screen.onKeyPressed((s, key, sc, mods) -> key == 65);
    screen.onMouseScrolled((s, x, y, h, v) -> {
      calls.incrementAndGet();
      return true;
    });
    Gui.open(screen);
    assertTrue(screen.keyPressed(65, 0, 0));
    assertFalse(screen.keyPressed(66, 0, 0));
    assertTrue(screen.mouseScrolled(1, 1, 0, -1));
    assertEquals(1, calls.get());
  }

  @Test
  void customComponentReceivesRenderAndClick() {
    AtomicInteger renders = new AtomicInteger();
    AtomicInteger clicks = new AtomicInteger();
    GuiCustom c =
        Gui.custom()
            .bounds(10, 10, 50, 50)
            .onRender((self, r, mx, my, pt) -> renders.incrementAndGet())
            .onClick((self, x, y, b) -> clicks.incrementAndGet() > 0)
            .build();
    GuiScreen screen = Gui.createScreen().build();
    screen.add(c);
    Gui.open(screen);
    screen.render(new NullRenderer(), 0, 0, 0f);
    assertEquals(1, renders.get());
    assertTrue(screen.mouseClicked(20, 20, 0));
    assertFalse(screen.mouseClicked(200, 200, 0));
    assertEquals(1, clicks.get());
  }

  @Test
  void scrollPanelScrollsAndHidesNativeChildrenOutsideView() {
    GuiButton top = Gui.button().position(0, 0).size(50, 20).build();
    GuiButton far = Gui.button().position(0, 200).size(50, 20).build();
    GuiScrollPanel panel = Gui.scrollPanel().bounds(0, 0, 100, 100).add(top, far).build();
    GuiScreen screen = Gui.createScreen().build();
    screen.add(panel);
    Gui.open(screen);
    screen.render(new NullRenderer(), 0, 0, 0f);

    FakeBackend.FakeWidget wTop = (FakeBackend.FakeWidget) top.nativeWidget();
    FakeBackend.FakeWidget wFar = (FakeBackend.FakeWidget) far.nativeWidget();
    assertTrue(wTop.visible);
    assertFalse(wFar.visible);
    assertEquals(120, panel.maxScroll());

    assertTrue(screen.mouseScrolled(10, 10, 0, -10));
    screen.render(new NullRenderer(), 0, 0, 0f);
    assertEquals(120.0, panel.scroll());
    assertFalse(wTop.visible);
    assertTrue(wFar.visible);
    assertEquals(80, wFar.y);
  }

  @Test
  void containerLayoutHelpersPlaceChildren() {
    GuiButton a = Gui.button().size(10, 5).build();
    GuiButton b = Gui.button().size(20, 6).build();
    GuiContainer c = Gui.container().add(a, b).build();
    c.stackVertical(2);
    assertEquals(0, a.y());
    assertEquals(7, b.y());
    c.stackHorizontal(3);
    assertEquals(13, b.x());
    c.grid(2, 30, 10, 1, 1);
    assertEquals(31, b.x());
    c.fitToChildren();
    assertEquals(51, c.width());
  }

  @Test
  void componentCannotBeAddedTwice() {
    GuiButton b = Gui.button().build();
    GuiScreen s = Gui.createScreen().build();
    s.add(b);
    assertThrows(IllegalArgumentException.class, () -> s.add(b));
  }

  @Test
  void findLocatesNestedComponentById() {
    GuiButton b = Gui.button().id("deep").build();
    GuiScreen s = Gui.createScreen().build();
    s.add(Gui.container().add(Gui.container().add(b).build()).build());
    assertSame(b, s.find("deep"));
    assertNull(s.find("missing"));
  }

  @Test
  void apiThrowsWithoutBackend() {
    Gui.setBackend(null);
    assertFalse(Gui.isAvailable());
    assertThrows(GuiUnavailableException.class, () -> Gui.open(Gui.createScreen().build()));
  }

  @Test
  void tooltipUsesNativeWhenSupported() {
    GuiButton b = Gui.button().tooltip("tip").build();
    GuiScreen s = Gui.createScreen().build();
    s.add(b);
    Gui.open(s);
    assertEquals("tip", ((FakeBackend.FakeWidget) b.nativeWidget()).tooltip.plain());
  }

  @Test
  void demoScreenOpensAndRenders() {
    GuiScreen demo = dev.xdpxi.xdlib.api.v7.gui.example.GuiExamples.demoScreen();
    Gui.open(demo);
    assertTrue(demo.width() > 0);
    demo.render(new NullRenderer(), 5, 5, 0f);
    assertNotNull(demo.find("hello").nativeWidget());
    assertNotNull(demo.find("name").nativeWidget());
  }

  @Test
  void demoHudRegistersAndRenders() {
    dev.xdpxi.xdlib.api.v7.gui.example.GuiExamples.registerHud();
    try {
      NullRenderer r = new NullRenderer();
      Hud.render(r, backend, 0f);
      assertTrue(
          r.calls.stream().anyMatch(c -> c.startsWith("text XDLib HUD")), r.calls.toString());
      assertTrue(r.stack.isEmpty());
    } finally {
      for (GuiOverlay o : Hud.overlays()) {
        Hud.unregister(o.id());
      }
    }
  }
}
