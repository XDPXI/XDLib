package dev.xdpxi.xdlib.api.v7.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class GuiTextTest {
  @Test
  void literalAndTranslatableKeepValues() {
    assertEquals(GuiText.Kind.LITERAL, GuiText.literal("a").kind());
    GuiText t = GuiText.translatable("k", 1, "x");
    assertEquals(GuiText.Kind.TRANSLATABLE, t.kind());
    assertEquals(2, t.args().length);
  }

  @Test
  void stylingReturnsNewInstancesAndKeepsOriginal() {
    GuiText base = GuiText.literal("a");
    GuiText styled = base.bold().italic().color(0x123456);
    assertFalse(base.hasStyle());
    assertTrue(styled.hasStyle());
    assertTrue(styled.isBold());
    assertTrue(styled.isItalic());
    assertEquals(0x123456, styled.color());
    assertEquals(-1, base.color());
  }

  @Test
  void appendBuildsPlainString() {
    assertEquals("ab", GuiText.literal("a").append("b").plain());
    assertEquals(
        "abc", GuiText.literal("a").append(GuiText.literal("b").bold()).append("c").plain());
  }

  @Test
  void nativeTextIsPassedThrough() {
    Object o = new Object();
    assertSame(o, GuiText.ofNative(o).nativeValue());
  }

  @Test
  void idParsing() {
    assertEquals(new GuiId("minecraft", "x/y"), GuiId.of("x/y"));
    assertEquals(new GuiId("mod", "x"), GuiId.of("mod:x"));
    assertEquals("mod:x", GuiId.of("mod", "x").toString());
  }

  @Test
  void colorHelpers() {
    assertEquals(0xFF102030, GuiColor.rgb(0x10, 0x20, 0x30));
    assertEquals(0x80FFFFFF, GuiColor.withAlpha(GuiColor.WHITE, 0x80));
    assertEquals(0x80000000, GuiColor.fade(GuiColor.BLACK, 0.5f));
  }
}
