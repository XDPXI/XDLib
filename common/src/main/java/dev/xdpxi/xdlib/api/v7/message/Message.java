package dev.xdpxi.xdlib.api.v7.message;

import dev.xdpxi.xdlib.api.v7.gui.GuiId;
import dev.xdpxi.xdlib.api.v7.gui.GuiText;
import dev.xdpxi.xdlib.api.v7.gui.OverlayAnchor;
import java.util.Collection;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * An animated on screen message. Build one, then queue it on the client with {@link #show} or send
 * it from the server with {@link #sendServer}.
 *
 * <pre>{@code
 * Message.builder(5f, "Hello")
 *     .color(0xFFAA00)
 *     .bold()
 *     .background()
 *     .anchor(OverlayAnchor.CENTER)
 *     .wrap(200)
 *     .fadeIn(0.5f)
 *     .slideUp(0.3f)
 *     .fadeOut(0.5f)
 *     .sendServer(player);
 * }</pre>
 *
 * <p>This class has no client only types, so a dedicated server can use it.
 */
public final class Message {
  /** Distance below the screen centre of a centred message when {@link #y} is not set. */
  public static final float DEFAULT_CENTER_Y = 55f;

  /** Distance that slide animations travel. */
  public static final float SLIDE_DISTANCE = 50f;

  final GuiText text;
  final float duration;
  Timeline timeline = new Timeline();
  float delay;

  float x;
  boolean xSet;
  float y;
  boolean ySet;

  /** Y offset from the parent, used when this is a subtext without {@link #y}. */
  float subtextOffset;

  float size = 1f;
  float rotationX;
  float rotationY;
  float rotationZ;
  int color = 0xFFFFFFFF;

  boolean bold;
  boolean italic;
  boolean underlined;
  boolean strikethrough;
  boolean obfuscated;
  GuiId font;
  boolean shadow = true;

  OverlayAnchor anchor = OverlayAnchor.CENTER;
  OverlayAnchor align = OverlayAnchor.CENTER;
  int wrapWidth = -1;

  boolean background;
  int backgroundColor = 0xFF000000;
  int borderTopColor = 0xFF39196A;
  int borderBottomColor = 0xFF190135;
  float rainbowSpeed = -1f;

  boolean animated = true;
  boolean typewriter;
  boolean typewriterCentered;
  float typewriterSpeed = 1f;
  ObfuscateMode obfuscateMode = ObfuscateMode.NONE;
  float obfuscateSpeed = 1f;
  TypingSound sound = TypingSound.NONE;

  Message subtext;
  Message parent;

  MessagePose pose;
  MessageLineRenderer lineRenderer;

  Message(float duration, GuiText text) {
    if (!(duration > 0)) {
      throw new IllegalArgumentException("duration must be positive: " + duration);
    }
    this.duration = duration;
    this.text = Objects.requireNonNull(text, "text");
  }

  /** Starts a message that stays for {@code duration} seconds. */
  public static Message builder(float duration, String text) {
    return new Message(duration, GuiText.literal(text));
  }

  /**
   * Starts a message from styled text. Literal and translatable text can be sent to a client.
   * Native components work only on the client that made them.
   */
  public static Message builder(float duration, GuiText text) {
    return new Message(duration, text);
  }

  // ------------------------------------------------------------ presets

  /** Achievement style message in the top left corner with a title and a subtitle. */
  public static Message toast(float duration, String title, String subtitle) {
    return builder(duration, title)
        .anchor(OverlayAnchor.TOP_LEFT)
        .wrap()
        .x(10f)
        .y(10f)
        .background()
        .slideLeft(0.3f)
        .slideOutRight(0.3f)
        .fadeIn(0.5f)
        .fadeOut(0.5f)
        .color(0xFFAA00)
        .underlined()
        .subtext(
            0f,
            subtitle,
            11f,
            sub ->
                sub.anchor(OverlayAnchor.TOP_LEFT)
                    .wrap()
                    .x(10f)
                    .size(1f)
                    .slideLeft(0.3f)
                    .slideOutRight(0.3f)
                    .fadeIn(0.5f)
                    .fadeOut(0.5f));
  }

  /** Message above the hotbar with a title and a subtitle. */
  public static Message popup(float duration, String title, String subtitle) {
    return builder(duration, title)
        .anchor(OverlayAnchor.CENTER)
        .wrap(200)
        .background()
        .slideUp(0.3f)
        .slideOutDown(0.3f)
        .fadeIn(0.5f)
        .fadeOut(0.5f)
        .color(0xFFAA00)
        .underlined()
        .subtext(
            0f,
            subtitle,
            8f,
            sub ->
                sub.anchor(OverlayAnchor.CENTER)
                    .wrap(200)
                    .size(1f)
                    .slideUp(0.3f)
                    .slideOutDown(0.3f)
                    .fadeIn(0.5f)
                    .fadeOut(0.5f));
  }

  // ------------------------------------------------------------ style

  /**
   * Text colour as {@code 0xRRGGBB} or {@code 0xAARRGGBB}. A zero alpha byte means opaque, as in
   * vanilla.
   */
  public Message color(int argb) {
    this.color = opaqueIfNoAlpha(argb);
    return this;
  }

  /** Text colour from red, green, blue and alpha components (0 to 255). */
  public Message color(int red, int green, int blue, int alpha) {
    this.color = (alpha & 0xFF) << 24 | (red & 0xFF) << 16 | (green & 0xFF) << 8 | (blue & 0xFF);
    return this;
  }

  /**
   * Applies a vanilla formatting code, the character after the section sign: {@code '0'-'9'} and
   * {@code 'a'-'f'} set the colour, {@code k l m n o} set a style.
   */
  public Message format(char code) {
    int index = "0123456789abcdef".indexOf(Character.toLowerCase(code));
    if (index >= 0) {
      return color(CHAT_COLORS[index]);
    }
    switch (Character.toLowerCase(code)) {
      case 'k':
        return obfuscated();
      case 'l':
        return bold();
      case 'm':
        return strikethrough();
      case 'n':
        return underlined();
      case 'o':
        return italic();
      default:
        throw new IllegalArgumentException("Unknown formatting code: " + code);
    }
  }

  private static final int[] CHAT_COLORS = {
    0x000000, 0x0000AA, 0x00AA00, 0x00AAAA, 0xAA0000, 0xAA00AA, 0xFFAA00, 0xAAAAAA,
    0x555555, 0x5555FF, 0x55FF55, 0x55FFFF, 0xFF5555, 0xFF55FF, 0xFFFF55, 0xFFFFFF
  };

  public Message bold() {
    this.bold = true;
    return this;
  }

  public Message italic() {
    this.italic = true;
    return this;
  }

  public Message underlined() {
    this.underlined = true;
    return this;
  }

  public Message strikethrough() {
    this.strikethrough = true;
    return this;
  }

  /** Vanilla magic text. For a reveal animation use {@link #obfuscate()}. */
  public Message obfuscated() {
    this.obfuscated = true;
    return this;
  }

  public Message font(MessageFont font) {
    this.font = font.id();
    return this;
  }

  /** A font from a resource pack, for example {@code mymod:title}. */
  public Message font(String id) {
    this.font = GuiId.of(id);
    return this;
  }

  public Message shadow(boolean shadow) {
    this.shadow = shadow;
    return this;
  }

  /** Scale of the text. 1 is vanilla size. Size animations replace it. */
  public Message size(float size) {
    this.size = size;
    return this;
  }

  /** Static rotation in degrees. */
  public Message rotation(float x, float y, float z) {
    this.rotationX = x;
    this.rotationY = y;
    this.rotationZ = z;
    return this;
  }

  // ------------------------------------------------------------ layout

  /** Screen point that the message is attached to. */
  public Message anchor(OverlayAnchor anchor) {
    this.anchor = Objects.requireNonNull(anchor, "anchor");
    return this;
  }

  /** Side of the anchored position that the text moves to, by half of its size. */
  public Message align(OverlayAnchor align) {
    this.align = Objects.requireNonNull(align, "align");
    return this;
  }

  /** Horizontal offset from the anchor in GUI pixels. */
  public Message x(float x) {
    this.x = x;
    this.xSet = true;
    return this;
  }

  /**
   * Vertical offset from the anchor in GUI pixels. The default is {@link #DEFAULT_CENTER_Y} for the
   * centre anchor and 0 for all other anchors.
   */
  public Message y(float y) {
    this.y = y;
    this.ySet = true;
    return this;
  }

  /** Wraps lines wider than {@code maxWidth} GUI pixels, and never wider than half the screen. */
  public Message wrap(int maxWidth) {
    this.wrapWidth = Math.max(0, maxWidth);
    return this;
  }

  /** Wraps lines wider than half the screen. */
  public Message wrap() {
    this.wrapWidth = 0;
    return this;
  }

  // ------------------------------------------------------------ background

  /** Draws a tooltip style box behind the text. */
  public Message background() {
    this.background = true;
    return this;
  }

  /** Box colour, {@code 0xRRGGBB} or {@code 0xAARRGGBB}. */
  public Message backgroundColor(int argb) {
    this.backgroundColor = opaqueIfNoAlpha(argb);
    return this;
  }

  public Message borderTopColor(int argb) {
    this.borderTopColor = opaqueIfNoAlpha(argb);
    return this;
  }

  public Message borderBottomColor(int argb) {
    this.borderBottomColor = opaqueIfNoAlpha(argb);
    return this;
  }

  /** Animated rainbow border. Also turns the background on. */
  public Message rainbow() {
    return rainbow(2f);
  }

  public Message rainbow(float speed) {
    this.background = true;
    this.rainbowSpeed = Math.max(0, speed);
    return this;
  }

  // ------------------------------------------------------------ animation

  /**
   * Seconds before the message appears. Call it before the animation helpers that use times. A
   * queued message counts the delay as part of its duration.
   */
  public Message delay(float seconds) {
    this.delay = Math.max(0, seconds);
    return this;
  }

  /** Turns all animation off. The message shows at its resting values for its duration. */
  public Message noAnimations() {
    this.animated = false;
    return this;
  }

  public Message fadeIn() {
    return fadeIn(1f);
  }

  public Message fadeIn(float seconds) {
    return intro(Track.ALPHA, seconds, 0, 1, Easing.OUT_SINE, false);
  }

  public Message fadeOut() {
    return fadeOut(1f);
  }

  public Message fadeOut(float seconds) {
    return outro(Track.ALPHA, seconds, 1, 0, Easing.OUT_SINE, false);
  }

  /** Moves up into place. */
  public Message slideUp() {
    return slideUp(1f);
  }

  public Message slideUp(float seconds) {
    return intro(Track.Y, seconds, SLIDE_DISTANCE, 0, Easing.OUT_CUBIC, true);
  }

  /** Moves down into place. */
  public Message slideDown() {
    return slideDown(1f);
  }

  public Message slideDown(float seconds) {
    return intro(Track.Y, seconds, -SLIDE_DISTANCE, 0, Easing.OUT_CUBIC, true);
  }

  /** Enters from the left side of the resting position. */
  public Message slideLeft() {
    return slideLeft(1f);
  }

  public Message slideLeft(float seconds) {
    return intro(Track.X, seconds, -SLIDE_DISTANCE, 0, Easing.OUT_CUBIC, true);
  }

  /** Enters from the right side of the resting position. */
  public Message slideRight() {
    return slideRight(1f);
  }

  public Message slideRight(float seconds) {
    return intro(Track.X, seconds, SLIDE_DISTANCE, 0, Easing.OUT_CUBIC, true);
  }

  public Message slideOutUp() {
    return slideOutUp(1f);
  }

  public Message slideOutUp(float seconds) {
    return outro(Track.Y, seconds, 0, -SLIDE_DISTANCE, Easing.OUT_CUBIC, true);
  }

  public Message slideOutDown() {
    return slideOutDown(1f);
  }

  public Message slideOutDown(float seconds) {
    return outro(Track.Y, seconds, 0, SLIDE_DISTANCE, Easing.OUT_CUBIC, true);
  }

  public Message slideOutLeft() {
    return slideOutLeft(1f);
  }

  public Message slideOutLeft(float seconds) {
    return outro(Track.X, seconds, 0, -SLIDE_DISTANCE, Easing.OUT_CUBIC, true);
  }

  public Message slideOutRight() {
    return slideOutRight(1f);
  }

  public Message slideOutRight(float seconds) {
    return outro(Track.X, seconds, 0, SLIDE_DISTANCE, Easing.OUT_CUBIC, true);
  }

  private Message intro(
      Track track, float seconds, float from, float to, Easing easing, boolean relative) {
    timeline.add(
        new Timeline.Transition(
            track, Timeline.Span.INTRO, 0, seconds, from, to, 0, 0, easing, relative));
    return this;
  }

  private Message outro(
      Track track, float seconds, float from, float to, Easing easing, boolean relative) {
    timeline.add(
        new Timeline.Transition(
            track, Timeline.Span.OUTRO, 0, seconds, from, to, 0, 0, easing, relative));
    return this;
  }

  /** Shakes the text on both axes. */
  public Message shake() {
    return shake(100f, 0.75f);
  }

  public Message shake(float speed, float intensity) {
    timeline.wave(Track.X, intensity, speed);
    timeline.wave(Track.Y, intensity, speed * 0.95f);
    return this;
  }

  /** Rocks the text in the screen plane. */
  public Message wave() {
    return wave(5f, 2.5f);
  }

  public Message wave(float speed, float intensity) {
    timeline.wave(Track.ROTATION_Z, intensity, speed);
    return this;
  }

  /** Types the text character by character, left aligned so that it does not move. */
  public Message typewriter() {
    return typewriter(1f, false);
  }

  /**
   * Types the text character by character.
   *
   * @param speed characters per game tick (1/20 second)
   * @param centered keep the typed part aligned to the anchor, the text moves while it grows
   */
  public Message typewriter(float speed, boolean centered) {
    if (!(speed > 0)) {
      throw new IllegalArgumentException("speed must be positive: " + speed);
    }
    this.typewriter = true;
    this.typewriterSpeed = speed;
    this.typewriterCentered = centered;
    return this;
  }

  /** Sound for each typed character. It needs {@link #typewriter}. */
  public Message sound(TypingSound sound) {
    this.sound = Objects.requireNonNull(sound, "sound");
    return this;
  }

  /** Starts obfuscated and reveals the characters in a random order. */
  public Message obfuscate() {
    return obfuscate(ObfuscateMode.RANDOM, 1f);
  }

  public Message obfuscate(float speed) {
    return obfuscate(ObfuscateMode.RANDOM, speed);
  }

  public Message obfuscate(ObfuscateMode mode) {
    return obfuscate(mode, 1f);
  }

  /**
   * @param mode order of the reveal
   * @param speed characters per game tick (1/20 second)
   */
  public Message obfuscate(ObfuscateMode mode, float speed) {
    if (!(speed > 0)) {
      throw new IllegalArgumentException("speed must be positive: " + speed);
    }
    this.obfuscateMode = Objects.requireNonNull(mode, "mode");
    this.obfuscateSpeed = speed;
    return this;
  }

  /** Gives direct access to the keyframe timeline for custom animations. */
  public Message animation(Consumer<Timeline> builder) {
    builder.accept(timeline);
    return this;
  }

  // ------------------------------------------------------------ subtext and hooks

  /** Adds a second line of text 10 pixels below, at 0.75 size. */
  public Message subtext(float delay, String text, Consumer<Message> builder) {
    return subtext(delay, text, 10f, builder);
  }

  public Message subtext(float delay, String text, float offset, Consumer<Message> builder) {
    return subtext(delay, GuiText.literal(text), offset, builder);
  }

  /**
   * Attaches a message to this one. The child has its own style and animations. It can have its own
   * subtext. It ends together with this message. Its delay counts from the moment this message
   * appears.
   *
   * @param offset vertical distance from this message in GUI pixels
   */
  public Message subtext(float delay, GuiText text, float offset, Consumer<Message> builder) {
    Message child = new Message(duration, text);
    child.parent = this;
    child.delay(delay);
    child.size = 0.75f;
    child.subtextOffset = offset;
    builder.accept(child);
    this.subtext = child;
    return this;
  }

  /** Lets a helper method configure this message. */
  public Message apply(Consumer<Message> consumer) {
    consumer.accept(this);
    return this;
  }

  /** Replaces the default positioning. Client only, not sent to clients. */
  public Message onPose(MessagePose pose) {
    this.pose = pose;
    return this;
  }

  /** Replaces the default line drawing. Client only, not sent to clients. */
  public Message onRender(MessageLineRenderer renderer) {
    this.lineRenderer = renderer;
    return this;
  }

  // ------------------------------------------------------------ delivery

  /** Client side: adds the message to the queue of this client. */
  public Message show() {
    Messages.show(this);
    return this;
  }

  /** Client side: a playback object to draw the message from your own render code. */
  public MessagePlayback play() {
    return new MessagePlayback(this);
  }

  /**
   * Server side: sends the message to a player. The player object is the native one ({@code
   * ServerPlayer}, {@code ServerPlayerEntity}, {@code EntityPlayerMP} or the Bukkit, BungeeCord or
   * Velocity player).
   */
  public void sendServer(Object player) {
    Messages.send(player, this);
  }

  public void sendServer(Collection<?> players) {
    Messages.send(players, this);
  }

  /**
   * Server side: sends the message to every player.
   *
   * @param server the native server object
   */
  public void sendServerToAll(Object server) {
    Messages.sendToAll(server, this);
  }

  // ------------------------------------------------------------ accessors

  public GuiText text() {
    return text;
  }

  public float duration() {
    return duration;
  }

  public Timeline timeline() {
    return timeline;
  }

  public Message subtext() {
    return subtext;
  }

  public Message parent() {
    return parent;
  }

  float effectiveX() {
    return x;
  }

  float effectiveY() {
    if (ySet) {
      return y;
    }
    if (parent != null) {
      return parent.effectiveY() + subtextOffset;
    }
    return anchor == OverlayAnchor.CENTER ? DEFAULT_CENTER_Y : 0;
  }

  /** Copy that later builder calls on the original do not change. */
  Message snapshot(Message newParent) {
    Message m = new Message(duration, text);
    m.parent = newParent;
    m.timeline = timeline.copy();
    m.delay = delay;
    m.x = x;
    m.xSet = xSet;
    m.y = y;
    m.ySet = ySet;
    m.subtextOffset = subtextOffset;
    m.size = size;
    m.rotationX = rotationX;
    m.rotationY = rotationY;
    m.rotationZ = rotationZ;
    m.color = color;
    m.bold = bold;
    m.italic = italic;
    m.underlined = underlined;
    m.strikethrough = strikethrough;
    m.obfuscated = obfuscated;
    m.font = font;
    m.shadow = shadow;
    m.anchor = anchor;
    m.align = align;
    m.wrapWidth = wrapWidth;
    m.background = background;
    m.backgroundColor = backgroundColor;
    m.borderTopColor = borderTopColor;
    m.borderBottomColor = borderBottomColor;
    m.rainbowSpeed = rainbowSpeed;
    m.animated = animated;
    m.typewriter = typewriter;
    m.typewriterCentered = typewriterCentered;
    m.typewriterSpeed = typewriterSpeed;
    m.obfuscateMode = obfuscateMode;
    m.obfuscateSpeed = obfuscateSpeed;
    m.sound = sound;
    m.pose = pose;
    m.lineRenderer = lineRenderer;
    m.subtext = subtext == null ? null : subtext.snapshot(m);
    return m;
  }

  private static int opaqueIfNoAlpha(int argb) {
    return (argb & 0xFC000000) == 0 ? argb | 0xFF000000 : argb;
  }
}
