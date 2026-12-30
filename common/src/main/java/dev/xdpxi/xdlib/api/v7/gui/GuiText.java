package dev.xdpxi.xdlib.api.v7.gui;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Version independent text. A backend converts it to the native Minecraft text component of the
 * running version ({@code Component} on Mojang names, {@code Text} on Yarn names), so Minecraft's
 * own font, formatting and translation system draws it.
 *
 * <p>Instances are immutable. Every style method returns a new instance.
 *
 * <pre>{@code
 * GuiText title = GuiText.literal("Hello").bold().color(0xFFAA00);
 * GuiText lang = GuiText.translatable("menu.singleplayer");
 * GuiText legacy = GuiText.literal("§aGreen §rnormal"); // section sign codes work as in vanilla
 * }</pre>
 */
public final class GuiText {
  /** Kind of text node. */
  public enum Kind {
    /** Plain string. */
    LITERAL,
    /** Translation key resolved by Minecraft's language system. */
    TRANSLATABLE,
    /** An existing native text component, passed through unchanged. */
    NATIVE
  }

  private static final GuiText EMPTY = new GuiText(Kind.LITERAL, "", new Object[0], null);

  private final Kind kind;
  private final String value;
  private final Object[] args;
  private final Object nativeValue;
  private int color = -1;
  private boolean bold;
  private boolean italic;
  private boolean underlined;
  private boolean strikethrough;
  private boolean obfuscated;
  private GuiId font;
  private List<GuiText> siblings = Collections.emptyList();

  private GuiText(Kind kind, String value, Object[] args, Object nativeValue) {
    this.kind = kind;
    this.value = value;
    this.args = args;
    this.nativeValue = nativeValue;
  }

  /** Text for a plain string. */
  public static GuiText literal(String text) {
    return new GuiText(Kind.LITERAL, Objects.requireNonNull(text, "text"), new Object[0], null);
  }

  /** Text for a translation key. Arguments may be strings, numbers or other {@link GuiText}. */
  public static GuiText translatable(String key, Object... args) {
    return new GuiText(
        Kind.TRANSLATABLE,
        Objects.requireNonNull(key, "key"),
        args == null ? new Object[0] : args,
        null);
  }

  /**
   * Wraps a native text component ({@code net.minecraft.network.chat.Component} or {@code
   * net.minecraft.text.Text}). Style methods then add to the native style.
   */
  public static GuiText ofNative(Object component) {
    return new GuiText(Kind.NATIVE, "", new Object[0], Objects.requireNonNull(component));
  }

  /** The empty text. */
  public static GuiText empty() {
    return EMPTY;
  }

  private GuiText copy() {
    GuiText t = new GuiText(kind, value, args, nativeValue);
    t.color = color;
    t.bold = bold;
    t.italic = italic;
    t.underlined = underlined;
    t.strikethrough = strikethrough;
    t.obfuscated = obfuscated;
    t.font = font;
    t.siblings = siblings;
    return t;
  }

  /** Returns a copy with the given RGB colour ({@code 0xRRGGBB}). */
  public GuiText color(int rgb) {
    GuiText t = copy();
    t.color = rgb & 0xFFFFFF;
    return t;
  }

  /** Returns a bold copy. */
  public GuiText bold() {
    GuiText t = copy();
    t.bold = true;
    return t;
  }

  /** Returns an italic copy. */
  public GuiText italic() {
    GuiText t = copy();
    t.italic = true;
    return t;
  }

  /** Returns an underlined copy. */
  public GuiText underlined() {
    GuiText t = copy();
    t.underlined = true;
    return t;
  }

  /** Returns a strikethrough copy. */
  public GuiText strikethrough() {
    GuiText t = copy();
    t.strikethrough = true;
    return t;
  }

  /** Returns an obfuscated ("magic") copy. */
  public GuiText obfuscated() {
    GuiText t = copy();
    t.obfuscated = true;
    return t;
  }

  /**
   * Returns a copy that uses the font, for example {@code xdlib:roboto}. Minecraft 1.7.10 and
   * 1.12.2 have one font and ignore it.
   */
  public GuiText font(GuiId id) {
    GuiText t = copy();
    t.font = Objects.requireNonNull(id, "id");
    return t;
  }

  /** Returns a copy with {@code next} appended after this text. */
  public GuiText append(GuiText next) {
    GuiText t = copy();
    List<GuiText> list = new ArrayList<>(siblings);
    list.add(Objects.requireNonNull(next, "next"));
    t.siblings = Collections.unmodifiableList(list);
    return t;
  }

  /** Returns a copy with all of {@code next} appended, in order. */
  public GuiText appendAll(List<GuiText> next) {
    GuiText t = copy();
    List<GuiText> list = new ArrayList<>(siblings);
    for (GuiText item : next) {
      list.add(Objects.requireNonNull(item, "next"));
    }
    t.siblings = Collections.unmodifiableList(list);
    return t;
  }

  /** Returns a copy with a literal string appended. */
  public GuiText append(String next) {
    return append(literal(next));
  }

  public Kind kind() {
    return kind;
  }

  /** Literal string or translation key. Empty for native text. */
  public String value() {
    return value;
  }

  /** Translation arguments. */
  public Object[] args() {
    return args.clone();
  }

  /** The wrapped native component, or {@code null}. */
  public Object nativeValue() {
    return nativeValue;
  }

  /** RGB colour or {@code -1} when unset. */
  public int color() {
    return color;
  }

  /** Font id or {@code null} for the default font. */
  public GuiId font() {
    return font;
  }

  public boolean isBold() {
    return bold;
  }

  public boolean isItalic() {
    return italic;
  }

  public boolean isUnderlined() {
    return underlined;
  }

  public boolean isStrikethrough() {
    return strikethrough;
  }

  public boolean isObfuscated() {
    return obfuscated;
  }

  /** Appended texts, in order. */
  public List<GuiText> siblings() {
    return siblings;
  }

  /** Whether any style flag or colour is set on this node. */
  public boolean hasStyle() {
    return color >= 0
        || bold
        || italic
        || underlined
        || strikethrough
        || obfuscated
        || font != null;
  }

  /** Best effort plain string (no translation). Useful for logs and tests. */
  public String plain() {
    StringBuilder sb = new StringBuilder(kind == Kind.NATIVE ? String.valueOf(nativeValue) : value);
    for (GuiText s : siblings) {
      sb.append(s.plain());
    }
    return sb.toString();
  }

  @Override
  public String toString() {
    return "GuiText[" + plain() + "]";
  }
}
