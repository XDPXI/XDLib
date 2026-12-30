package dev.xdpxi.xdlib.api.v7.message;

import dev.xdpxi.xdlib.api.v7.gui.GuiId;
import dev.xdpxi.xdlib.api.v7.gui.GuiText;
import dev.xdpxi.xdlib.api.v7.gui.OverlayAnchor;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInput;
import java.io.DataInputStream;
import java.io.DataOutput;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.regex.Pattern;

/**
 * Binary form of a message, the same on every loader and Minecraft version. {@code onPose} and
 * {@code onRender} hooks are code and are not part of it.
 */
public final class MessageCodec {
  private static final int FORMAT = 1;

  /** Largest payload that every supported loader accepts. */
  public static final int MAX_BYTES = 30000;

  private static final int MAX_DEPTH = 8;
  // A server is not trusted. These limits bound what one payload can make a client do.
  private static final float MAX_SECONDS = 600;
  private static final float MAX_SIZE = 64;
  private static final int MAX_TEXT_NODES = 256;
  private static final int MAX_TRANSLATABLE_NODES = 8;

  /** Longest translation key or argument. An unknown key is used as the format string. */
  private static final int MAX_FORMAT_LENGTH = 256;

  private static final int MAX_ARGS = 8;

  /** The only placeholders that every Minecraft version formats in bounded space. */
  private static final Pattern PLACEHOLDER = Pattern.compile("%(?:[1-8]\\$)?s|%%");

  private static final Pattern FONT_ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");

  private MessageCodec() {}

  public static byte[] encode(Message message) {
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    try (DataOutputStream out = new DataOutputStream(bytes)) {
      out.writeByte(FORMAT);
      write(out, message, 0);
    } catch (IOException e) {
      throw new IllegalStateException("Cannot encode message", e);
    }
    if (bytes.size() > MAX_BYTES) {
      throw new IllegalArgumentException(
          "Message is too large to send: " + bytes.size() + " bytes, limit " + MAX_BYTES);
    }
    return bytes.toByteArray();
  }

  /**
   * @throws IllegalArgumentException if the data is not a message of this format
   */
  public static Message decode(byte[] data) {
    if (data == null || data.length > MAX_BYTES) {
      throw new IllegalArgumentException("Bad message size");
    }
    try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(data))) {
      int format = in.readUnsignedByte();
      if (format != FORMAT) {
        throw new IllegalArgumentException("Unknown message format: " + format);
      }
      return read(in, null, 0, new int[2]);
    } catch (IOException e) {
      throw new IllegalArgumentException("Cut off message data", e);
    }
  }

  static <T> T value(T[] values, int index) {
    if (index >= values.length) {
      throw new IllegalArgumentException("Bad enum value: " + index);
    }
    return values[index];
  }

  private static void write(DataOutput out, Message m, int depth) throws IOException {
    writeText(out, m.text, 0);
    out.writeFloat(m.duration);
    out.writeFloat(m.delay);
    out.writeFloat(m.x);
    out.writeBoolean(m.xSet);
    out.writeFloat(m.y);
    out.writeBoolean(m.ySet);
    out.writeFloat(m.subtextOffset);
    out.writeFloat(m.size);
    out.writeFloat(m.rotationX);
    out.writeFloat(m.rotationY);
    out.writeFloat(m.rotationZ);
    out.writeInt(m.color);
    out.writeBoolean(m.bold);
    out.writeBoolean(m.italic);
    out.writeBoolean(m.underlined);
    out.writeBoolean(m.strikethrough);
    out.writeBoolean(m.obfuscated);
    out.writeUTF(m.font == null ? "" : m.font.toString());
    out.writeBoolean(m.shadow);
    out.writeByte(m.anchor.ordinal());
    out.writeByte(m.align.ordinal());
    out.writeInt(m.wrapWidth);
    out.writeBoolean(m.background);
    out.writeInt(m.backgroundColor);
    out.writeInt(m.borderTopColor);
    out.writeInt(m.borderBottomColor);
    out.writeFloat(m.rainbowSpeed);
    out.writeBoolean(m.animated);
    out.writeBoolean(m.typewriter);
    out.writeBoolean(m.typewriterCentered);
    out.writeFloat(m.typewriterSpeed);
    out.writeByte(m.obfuscateMode.ordinal());
    out.writeFloat(m.obfuscateSpeed);
    out.writeByte(m.sound.ordinal());
    m.timeline.write(out);
    out.writeBoolean(m.subtext != null);
    if (m.subtext != null) {
      if (depth >= MAX_DEPTH) {
        throw new IllegalArgumentException("Subtext is nested too deeply");
      }
      write(out, m.subtext, depth + 1);
    }
  }

  private static Message read(DataInput in, Message parent, int depth, int[] nodes)
      throws IOException {
    GuiText text = readText(in, 0, nodes);
    Message m = new Message(range(in, 0.05f, MAX_SECONDS), text);
    m.parent = parent;
    m.delay = range(in, 0, MAX_SECONDS);
    m.x = finite(in);
    m.xSet = in.readBoolean();
    m.y = finite(in);
    m.ySet = in.readBoolean();
    m.subtextOffset = finite(in);
    m.size = range(in, 0, MAX_SIZE);
    m.rotationX = finite(in);
    m.rotationY = finite(in);
    m.rotationZ = finite(in);
    m.color = in.readInt();
    m.bold = in.readBoolean();
    m.italic = in.readBoolean();
    m.underlined = in.readBoolean();
    m.strikethrough = in.readBoolean();
    m.obfuscated = in.readBoolean();
    String font = in.readUTF();
    m.font = font.isEmpty() ? null : font(font);
    m.shadow = in.readBoolean();
    m.anchor = value(OverlayAnchor.values(), in.readUnsignedByte());
    m.align = value(OverlayAnchor.values(), in.readUnsignedByte());
    m.wrapWidth = in.readInt();
    m.background = in.readBoolean();
    m.backgroundColor = in.readInt();
    m.borderTopColor = in.readInt();
    m.borderBottomColor = in.readInt();
    m.rainbowSpeed = finite(in);
    m.animated = in.readBoolean();
    m.typewriter = in.readBoolean();
    m.typewriterCentered = in.readBoolean();
    m.typewriterSpeed = range(in, 0.001f, 1000);
    m.obfuscateMode = value(ObfuscateMode.values(), in.readUnsignedByte());
    m.obfuscateSpeed = range(in, 0.001f, 1000);
    m.sound = value(TypingSound.values(), in.readUnsignedByte());
    m.timeline.read(in);
    if (in.readBoolean()) {
      if (depth >= MAX_DEPTH) {
        throw new IllegalArgumentException("Subtext is nested too deeply");
      }
      m.subtext = read(in, m, depth + 1, nodes);
    }
    return m;
  }

  private static void writeText(DataOutput out, GuiText t, int depth) throws IOException {
    if (t.kind() == GuiText.Kind.NATIVE) {
      throw new IllegalArgumentException("A native text component cannot be sent to a client");
    }
    if (depth > MAX_DEPTH) {
      throw new IllegalArgumentException("Text is nested too deeply");
    }
    out.writeByte(t.kind().ordinal());
    out.writeUTF(t.value());
    out.writeInt(t.color());
    out.writeByte(
        (t.isBold() ? 1 : 0)
            | (t.isItalic() ? 2 : 0)
            | (t.isUnderlined() ? 4 : 0)
            | (t.isStrikethrough() ? 8 : 0)
            | (t.isObfuscated() ? 16 : 0));
    out.writeUTF(t.font() == null ? "" : t.font().toString());
    Object[] args = t.args();
    out.writeByte(args.length);
    for (Object arg : args) {
      writeText(
          out,
          arg instanceof GuiText ? (GuiText) arg : GuiText.literal(String.valueOf(arg)),
          depth + 1);
    }
    out.writeShort(t.siblings().size());
    for (GuiText sibling : t.siblings()) {
      writeText(out, sibling, depth + 1);
    }
  }

  static float finite(DataInput in) throws IOException {
    float value = in.readFloat();
    if (Float.isNaN(value) || Float.isInfinite(value)) {
      throw new IllegalArgumentException("Number is not finite");
    }
    return value;
  }

  private static float range(DataInput in, float min, float max) throws IOException {
    float value = finite(in);
    if (value < min || value > max) {
      throw new IllegalArgumentException("Number out of range: " + value);
    }
    return value;
  }

  private static GuiId font(String id) {
    if (!FONT_ID.matcher(id).matches()) {
      throw new IllegalArgumentException("Bad font id");
    }
    return GuiId.of(id);
  }

  /** {@code nodes} counts all text nodes and the translatable ones of the whole payload. */
  private static GuiText readText(DataInput in, int depth, int[] nodes) throws IOException {
    if (depth > MAX_DEPTH || ++nodes[0] > MAX_TEXT_NODES) {
      throw new IllegalArgumentException("Text is nested too deeply");
    }
    GuiText.Kind kind = value(GuiText.Kind.values(), in.readUnsignedByte());
    if (kind == GuiText.Kind.NATIVE) {
      throw new IllegalArgumentException("Native text in message data");
    }
    String value = in.readUTF();
    int color = in.readInt();
    int style = in.readUnsignedByte();
    String font = in.readUTF();
    int argCount = in.readUnsignedByte();
    if (kind == GuiText.Kind.TRANSLATABLE
        && (++nodes[1] > MAX_TRANSLATABLE_NODES
            || value.length() > MAX_FORMAT_LENGTH
            || argCount > MAX_ARGS
            || PLACEHOLDER.matcher(value).replaceAll("").indexOf('%') >= 0)) {
      throw new IllegalArgumentException("Translatable text is too large");
    }
    if (kind == GuiText.Kind.LITERAL && argCount > 0) {
      throw new IllegalArgumentException("Literal text with arguments");
    }
    Object[] args = new Object[argCount];
    for (int i = 0; i < args.length; i++) {
      GuiText arg = readText(in, depth + 1, nodes);
      // Nested translations multiply, so an argument is one short literal.
      if (arg.kind() != GuiText.Kind.LITERAL
          || !arg.siblings().isEmpty()
          || arg.value().length() > MAX_FORMAT_LENGTH) {
        throw new IllegalArgumentException("Bad translation argument");
      }
      args[i] = arg;
    }
    GuiText t =
        kind == GuiText.Kind.LITERAL ? GuiText.literal(value) : GuiText.translatable(value, args);
    if (color >= 0) {
      t = t.color(color);
    }
    if ((style & 1) != 0) {
      t = t.bold();
    }
    if ((style & 2) != 0) {
      t = t.italic();
    }
    if ((style & 4) != 0) {
      t = t.underlined();
    }
    if ((style & 8) != 0) {
      t = t.strikethrough();
    }
    if ((style & 16) != 0) {
      t = t.obfuscated();
    }
    if (!font.isEmpty()) {
      t = t.font(font(font));
    }
    int siblings = in.readUnsignedShort();
    for (int i = 0; i < siblings; i++) {
      t = t.append(readText(in, depth + 1, nodes));
    }
    return t;
  }
}
