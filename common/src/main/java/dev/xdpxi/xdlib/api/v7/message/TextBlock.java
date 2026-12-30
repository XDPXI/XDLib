package dev.xdpxi.xdlib.api.v7.message;

import dev.xdpxi.xdlib.api.v7.gui.GuiText;
import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;

/** The characters of a message with their style, broken into lines. */
final class TextBlock {

  /** One code point with the text node that gives its style. */
  static final class Glyph {
    final int codePoint;
    final GuiText style;

    Glyph(int codePoint, GuiText style) {
      this.codePoint = codePoint;
      this.style = style;
    }
  }

  private TextBlock() {}

  /** Longer text is cut, so that a translation cannot make layout run without end. */
  static final int MAX_GLYPHS = 4096;

  /** A line never gets longer, also when its characters have no width. */
  private static final int MAX_LINE_GLYPHS = 512;

  /**
   * Flattens literal text and its siblings. A section sign code changes the style of the glyphs
   * that follow it, as in vanilla, and is not a glyph itself.
   */
  static List<Glyph> glyphs(GuiText text) {
    List<Glyph> out = new ArrayList<>();
    add(out, text, GuiText.literal(""));
    return out;
  }

  private static void add(List<Glyph> out, GuiText node, GuiText inherited) {
    GuiText base = merge(inherited, node);
    GuiText style = base;
    String value = node.value();
    for (int i = 0; i < value.length() && out.size() < MAX_GLYPHS; ) {
      int cp = value.codePointAt(i);
      i += Character.charCount(cp);
      if (cp == '\u00a7' && i < value.length()) {
        style = code(base, style, Character.toLowerCase(value.charAt(i++)));
        continue;
      }
      if (cp != '\r') {
        out.add(new Glyph(cp, style));
      }
    }
    for (GuiText sibling : node.siblings()) {
      add(out, sibling, base);
    }
  }

  private static GuiText code(GuiText base, GuiText style, char code) {
    int color = "0123456789abcdef".indexOf(code);
    if (color >= 0) {
      return base.color(COLORS[color]);
    }
    switch (code) {
      case 'k':
        return style.obfuscated();
      case 'l':
        return style.bold();
      case 'm':
        return style.strikethrough();
      case 'n':
        return style.underlined();
      case 'o':
        return style.italic();
      case 'r':
        return base;
      default:
        return style;
    }
  }

  private static final int[] COLORS = {
    0x000000, 0x0000AA, 0x00AA00, 0x00AAAA, 0xAA0000, 0xAA00AA, 0xFFAA00, 0xAAAAAA,
    0x555555, 0x5555FF, 0x55FF55, 0x55FFFF, 0xFF5555, 0xFF55FF, 0xFFFF55, 0xFFFFFF
  };

  /** An empty literal with the style of {@code outer} overridden by the style of {@code inner}. */
  private static GuiText merge(GuiText outer, GuiText inner) {
    GuiText t = GuiText.literal("");
    int color = inner.color() >= 0 ? inner.color() : outer.color();
    if (color >= 0) {
      t = t.color(color);
    }
    if (inner.isBold() || outer.isBold()) {
      t = t.bold();
    }
    if (inner.isItalic() || outer.isItalic()) {
      t = t.italic();
    }
    if (inner.isUnderlined() || outer.isUnderlined()) {
      t = t.underlined();
    }
    if (inner.isStrikethrough() || outer.isStrikethrough()) {
      t = t.strikethrough();
    }
    if (inner.isObfuscated() || outer.isObfuscated()) {
      t = t.obfuscated();
    }
    if (inner.font() != null) {
      t = t.font(inner.font());
    } else if (outer.font() != null) {
      t = t.font(outer.font());
    }
    return t;
  }

  /** Builds the text of glyphs {@code from} to {@code to}, obfuscating those marked hidden. */
  static GuiText text(List<Glyph> glyphs, int from, int to, int offset, boolean[] hidden) {
    List<GuiText> runs = new ArrayList<>();
    StringBuilder run = new StringBuilder();
    GuiText style = null;
    boolean obfuscated = false;
    for (int i = from; i < to; i++) {
      Glyph g = glyphs.get(i);
      boolean hide =
          hidden != null && offset + i - from < hidden.length && hidden[offset + i - from];
      if (run.length() > 0 && (g.style != style || hide != obfuscated)) {
        runs.add(run(run.toString(), style, obfuscated));
        run.setLength(0);
      }
      style = g.style;
      obfuscated = hide;
      run.appendCodePoint(g.codePoint);
    }
    if (run.length() > 0) {
      runs.add(run(run.toString(), style, obfuscated));
    }
    return GuiText.literal("").appendAll(runs);
  }

  private static GuiText run(String value, GuiText style, boolean obfuscated) {
    GuiText t = merge(GuiText.literal(""), style);
    GuiText literal = GuiText.literal(value);
    if (t.color() >= 0) {
      literal = literal.color(t.color());
    }
    if (t.isBold()) {
      literal = literal.bold();
    }
    if (t.isItalic()) {
      literal = literal.italic();
    }
    if (t.isUnderlined()) {
      literal = literal.underlined();
    }
    if (t.isStrikethrough()) {
      literal = literal.strikethrough();
    }
    if (t.isObfuscated() || obfuscated) {
      literal = literal.obfuscated();
    }
    if (t.font() != null) {
      literal = literal.font(t.font());
    }
    return literal;
  }

  /** A line: glyph range {@code [start, end)} of the full text. */
  static final class Line {
    final int start;
    final int end;

    Line(int start, int end) {
      this.start = start;
      this.end = end;
    }
  }

  /**
   * Splits at line breaks. With {@code maxWidth > 0} also splits at the last space that fits, or in
   * the middle of a word that is wider than a line.
   */
  static List<Line> lines(List<Glyph> glyphs, int maxWidth, ToIntFunction<GuiText> width) {
    List<Line> lines = new ArrayList<>();
    int start = 0;
    int space = -1;
    for (int i = 0; i < glyphs.size(); i++) {
      int cp = glyphs.get(i).codePoint;
      if (cp == '\n') {
        lines.add(new Line(start, i));
        start = i + 1;
        space = -1;
        continue;
      }
      if (cp == ' ') {
        space = i;
        continue;
      }
      if (maxWidth > 0
          && i > start
          && (i - start >= MAX_LINE_GLYPHS
              || width.applyAsInt(text(glyphs, start, i + 1, start, null)) > maxWidth)) {
        if (space > start) {
          lines.add(new Line(start, space));
          start = space + 1;
        } else {
          lines.add(new Line(start, i));
          start = i;
        }
        space = -1;
      }
    }
    lines.add(new Line(start, glyphs.size()));
    return lines;
  }
}
