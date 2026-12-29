package dev.xdpxi.xdlib.api.v7.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class HudTest {
  private FakeBackend backend;

  @BeforeEach
  void setUp() {
    backend = new FakeBackend();
    Gui.setBackend(backend);
  }

  @AfterEach
  void tearDown() {
    for (GuiOverlay o : Hud.overlays()) {
      Hud.unregister(o.id());
    }
    Gui.setBackend(null);
  }

  private static GuiOverlay add(String id, OverlayLayer layer, int priority, List<String> order) {
    return Hud.overlay(id)
        .layer(layer)
        .priority(priority)
        .size(10, 10)
        .render((r, c) -> order.add(id))
        .register();
  }

  @Test
  void drawsByLayerThenPriorityThenRegistration() {
    List<String> order = new ArrayList<>();
    add("top", OverlayLayer.TOP, 0, order);
    add("b2", OverlayLayer.DEFAULT, 5, order);
    add("b1", OverlayLayer.DEFAULT, 5, order);
    add("low", OverlayLayer.DEFAULT, -1, order);
    add("bg", OverlayLayer.BACKGROUND, 100, order);
    add("fg", OverlayLayer.FOREGROUND, 0, order);

    Hud.render(new NullRenderer(), backend, 0f);

    assertEquals(List.of("bg", "low", "b2", "b1", "fg", "top"), order);
  }

  @Test
  void changingPriorityResortsAfterSortCall() {
    List<String> order = new ArrayList<>();
    GuiOverlay a = add("a", OverlayLayer.DEFAULT, 0, order);
    add("b", OverlayLayer.DEFAULT, 1, order);
    a.setPriority(2);
    Hud.sort();
    Hud.render(new NullRenderer(), backend, 0f);
    assertEquals(List.of("b", "a"), order);
  }

  @Test
  void duplicateIdIsRejected() {
    add("dup", OverlayLayer.DEFAULT, 0, new ArrayList<>());
    assertThrows(
        IllegalArgumentException.class,
        () -> add("dup", OverlayLayer.DEFAULT, 0, new ArrayList<>()));
  }

  @Test
  void disabledHiddenAndConditionalOverlaysDoNotDraw() {
    AtomicInteger n = new AtomicInteger();
    boolean[] cond = {false};
    GuiOverlay o =
        Hud.overlay("x")
            .visibleWhen(() -> cond[0])
            .render((r, c) -> n.incrementAndGet())
            .register();
    Hud.render(new NullRenderer(), backend, 0f);
    assertEquals(0, n.get());

    cond[0] = true;
    Hud.render(new NullRenderer(), backend, 0f);
    assertEquals(1, n.get());

    o.disable();
    Hud.render(new NullRenderer(), backend, 0f);
    assertEquals(1, n.get());
    assertTrue(Hud.setEnabled("x", true));

    o.setVisible(false);
    Hud.render(new NullRenderer(), backend, 0f);
    assertEquals(1, n.get());
  }

  @Test
  void hudHiddenAndScreenOpenRulesApply() {
    AtomicInteger hide = new AtomicInteger();
    AtomicInteger screenHide = new AtomicInteger();
    Hud.overlay("a").render((r, c) -> hide.incrementAndGet()).register();
    Hud.overlay("b").hideWithScreen(true).render((r, c) -> screenHide.incrementAndGet()).register();

    backend.hudHidden = true;
    Hud.render(new NullRenderer(), backend, 0f);
    assertEquals(0, hide.get());

    backend.hudHidden = false;
    backend.screenOpen = true;
    Hud.render(new NullRenderer(), backend, 0f);
    assertEquals(1, hide.get());
    assertEquals(0, screenHide.get());
  }

  @Test
  void anchorOffsetAndScaleMoveTheOrigin() {
    NullRenderer r = new NullRenderer();
    Hud.overlay("pos")
        .anchor(OverlayAnchor.BOTTOM_RIGHT)
        .offset(-4, -6)
        .scale(2f)
        .size(10, 8)
        .render((rr, c) -> {})
        .register();
    Hud.render(r, backend, 0f);
    // screen 320x240, scaled size 20x16 => x = 300-4, y = 224-6
    assertTrue(r.calls.contains("translate 296.0,218.0"), r.calls.toString());
    assertTrue(r.calls.contains("scale 2.0,2.0"));
    assertTrue(r.stack.isEmpty());
  }

  @Test
  void centerAnchorUsesHalfDifference() {
    assertEquals(155, OverlayAnchor.CENTER.x(320, 10));
    assertEquals(110, OverlayAnchor.CENTER.y(240, 20));
    assertEquals(0, OverlayAnchor.TOP_LEFT.x(320, 10));
    assertEquals(310, OverlayAnchor.TOP_RIGHT.x(320, 10));
  }

  @Test
  void throwingOverlayIsDisabledNotPropagated() {
    GuiOverlay bad =
        Hud.overlay("bad")
            .render((r, c) -> {
              throw new IllegalStateException("boom");
            })
            .register();
    AtomicInteger ok = new AtomicInteger();
    Hud.overlay("good").render((r, c) -> ok.incrementAndGet()).register();

    Hud.render(new NullRenderer(), backend, 0f);
    Hud.render(new NullRenderer(), backend, 0f);

    assertFalse(bad.isEnabled());
    assertEquals(2, ok.get());
  }

  @Test
  void lifecycleCallbacksRunOnRegisterAndUnregister() {
    AtomicInteger reg = new AtomicInteger();
    AtomicInteger unreg = new AtomicInteger();
    Hud.overlay("life")
        .onRegister(reg::incrementAndGet)
        .onUnregister(unreg::incrementAndGet)
        .render((r, c) -> {})
        .register();
    assertEquals(1, reg.get());
    assertTrue(Hud.unregister("life"));
    assertFalse(Hud.unregister("life"));
    assertEquals(1, unreg.get());
  }

  @Test
  void textOverlaySizesItselfFromText() {
    NullRenderer r = new NullRenderer();
    GuiOverlay o =
        Hud.text("t")
            .text(() -> GuiText.literal("hello"))
            .padding(2)
            .background(0x80000000)
            .register();
    Hud.render(r, backend, 0f);
    assertEquals(5 * 6 + 4, o.width());
    assertEquals(9 + 4, o.height());
    assertTrue(r.calls.stream().anyMatch(s -> s.startsWith("text hello@2,2")), r.calls.toString());
  }

  @Test
  void textureOverlayRequiresTexture() {
    assertThrows(IllegalStateException.class, () -> Hud.texture("none").build());
    NullRenderer r = new NullRenderer();
    Hud.texture("tex").sprite(GuiId.of("minecraft:hud/heart/full")).size(9, 9).register();
    Hud.render(r, backend, 0f);
    assertTrue(r.calls.contains("sprite minecraft:hud/heart/full"));
  }

  @Test
  void invalidScaleIsRejected() {
    assertThrows(IllegalArgumentException.class, () -> Hud.overlay("s").scale(0f));
  }
}
