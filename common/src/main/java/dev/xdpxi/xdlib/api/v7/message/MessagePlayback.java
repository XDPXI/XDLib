package dev.xdpxi.xdlib.api.v7.message;

import dev.xdpxi.xdlib.api.v7.gui.Gui;
import dev.xdpxi.xdlib.api.v7.gui.GuiRenderer;
import dev.xdpxi.xdlib.api.v7.gui.GuiText;
import dev.xdpxi.xdlib.api.v7.gui.OverlayAnchor;
import java.util.List;
import java.util.Random;

/**
 * One run of a message: the play time and everything that depends on it. Client side only. Get one
 * with {@link Message#play} to draw a message yourself:
 *
 * <pre>{@code
 * MessagePlayback playback = Message.builder(5f, "Hi").fadeIn().play();
 * // every frame
 * playback.render(renderer, secondsSinceLastFrame);
 * }</pre>
 */
public final class MessagePlayback {
  private static final float MAX_SCALE = 64;
  private static final float MAX_OFFSET = 100_000;

  private final Node root;
  private final float duration;
  private float time;

  MessagePlayback(Message message) {
    Message copy = message.snapshot(null);
    this.duration = copy.duration;
    this.root = new Node(copy, 0, new Random());
  }

  /** Seconds played. */
  public float time() {
    return time;
  }

  public boolean isFinished() {
    return time >= duration;
  }

  /** Moves the play time. */
  public void seek(float seconds) {
    time = Math.max(0, Math.min(seconds, duration));
    for (Node n = root; n != null; n = n.child) {
      n.soundedGlyphs = n.typedGlyphs(time - n.start);
    }
  }

  /**
   * Advances the time and draws one frame. Nothing is drawn after the end. A delta of 0 draws the
   * current frame again.
   */
  public void render(GuiRenderer renderer, float deltaSeconds) {
    if (deltaSeconds > 0) {
      time += deltaSeconds;
    }
    if (isFinished()) {
      return;
    }
    draw(renderer, time, true);
  }

  /** Draws the resting state: all text, no animation. */
  public void renderStatic(GuiRenderer renderer) {
    draw(renderer, time, false);
  }

  private void draw(GuiRenderer r, float now, boolean animate) {
    int screenWidth = r.guiWidth();
    int screenHeight = r.guiHeight();
    for (Node n = root; n != null; n = n.child) {
      n.layout(r, screenWidth);
    }
    float rootSize = root.size(now, animate);
    if (!(rootSize > 0)) {
      return;
    }
    float blockWidth = 0;
    float blockHeight = 0;
    float xOffset = 0;
    float yOffset = 0;
    for (Node n = root; n != null; n = n.child) {
      if (n != root) {
        xOffset += Math.max(0, n.message.effectiveX() - n.message.parent.effectiveX());
        yOffset += Math.max(0, n.message.effectiveY() - n.message.parent.effectiveY());
      }
      float scale = n == root ? 1 : n.message.size / root.message.size;
      blockWidth = Math.max(blockWidth, xOffset + n.width * scale);
      blockHeight = Math.max(blockHeight, yOffset + n.height * scale);
    }
    for (Node n = root; n != null; n = n.child) {
      n.draw(r, now, animate, blockWidth, blockHeight, rootSize, screenWidth, screenHeight);
    }
  }

  private static final class Node {
    final Message message;
    final Node child;

    /** Time at which this text appears: its delay after the parent appears. */
    final float start;

    /** Order in which obfuscated glyphs become readable. */
    private int[] revealOrder;

    private final Random random;

    private List<TextBlock.Glyph> glyphs;
    private List<TextBlock.Line> lines;
    private int layoutWidth = -1;
    private int[] lineWidths;
    private float[] typeTimes;
    int soundedGlyphs;
    float width;
    float height;

    Node(Message message, float parentStart, Random random) {
      this.message = message;
      this.start = parentStart + message.delay;
      this.random = random;
      this.child = message.subtext == null ? null : new Node(message.subtext, start, random);
    }

    void layout(GuiRenderer r, int screenWidth) {
      if (glyphs == null) {
        GuiText text = message.text;
        if (text.kind() != GuiText.Kind.LITERAL) {
          String resolved = Gui.backend().plainText(text);
          text = copyStyle(text, GuiText.literal(resolved));
        }
        glyphs = TextBlock.glyphs(applyStyle(text));
        if (message.typewriter) {
          typeTimes = typeTimes(glyphs, message.typewriterSpeed);
        }
        if (message.obfuscateMode != ObfuscateMode.NONE) {
          revealOrder = revealOrder(glyphs.size(), message.obfuscateMode, random);
        }
      }
      int maxWidth = 0;
      if (message.wrapWidth >= 0) {
        maxWidth = screenWidth / 2;
        if (message.wrapWidth > 0) {
          maxWidth = Math.min(maxWidth, message.wrapWidth);
        }
      }
      if (lines != null && layoutWidth == maxWidth) {
        return;
      }
      layoutWidth = maxWidth;
      lines = TextBlock.lines(glyphs, maxWidth, r::textWidth);
      lineWidths = new int[lines.size()];
      width = 0;
      for (int i = 0; i < lines.size(); i++) {
        TextBlock.Line line = lines.get(i);
        lineWidths[i] = r.textWidth(TextBlock.text(glyphs, line.start, line.end, line.start, null));
        width = Math.max(width, lineWidths[i]);
      }
      height = 8 + (lines.size() - 1) * 10;
    }

    private GuiText applyStyle(GuiText text) {
      GuiText t = GuiText.literal("");
      if (message.bold) {
        t = t.bold();
      }
      if (message.italic) {
        t = t.italic();
      }
      if (message.underlined) {
        t = t.underlined();
      }
      if (message.strikethrough) {
        t = t.strikethrough();
      }
      if (message.obfuscated) {
        t = t.obfuscated();
      }
      if (message.font != null) {
        t = t.font(message.font);
      }
      return t.append(text);
    }

    private static GuiText copyStyle(GuiText from, GuiText to) {
      GuiText t = to;
      if (from.color() >= 0) {
        t = t.color(from.color());
      }
      if (from.isBold()) {
        t = t.bold();
      }
      if (from.isItalic()) {
        t = t.italic();
      }
      if (from.isUnderlined()) {
        t = t.underlined();
      }
      if (from.isStrikethrough()) {
        t = t.strikethrough();
      }
      if (from.isObfuscated()) {
        t = t.obfuscated();
      }
      if (from.font() != null) {
        t = t.font(from.font());
      }
      return t;
    }

    /**
     * Time at which each glyph is typed. Spaces appear with the next glyph, commas and stops pause.
     */
    private static float[] typeTimes(List<TextBlock.Glyph> glyphs, float speed) {
      float step = 0.05f / speed;
      float[] times = new float[glyphs.size()];
      float at = 0;
      for (int i = 0; i < times.length; i++) {
        int cp = glyphs.get(i).codePoint;
        if (cp != ' ') {
          at += step;
        }
        times[i] = at;
        if (cp == ',') {
          at += 3 * step;
        } else if (cp == '.') {
          at += 5 * step;
        }
      }
      return times;
    }

    private static int[] revealOrder(int count, ObfuscateMode mode, Random random) {
      int[] order = new int[count];
      for (int i = 0; i < count; i++) {
        order[i] = i;
      }
      if (mode == ObfuscateMode.RIGHT) {
        for (int i = 0; i < count; i++) {
          order[i] = count - 1 - i;
        }
      } else if (mode == ObfuscateMode.CENTER) {
        int left = (count - 1) / 2;
        int right = left + 1;
        for (int i = 0; i < count; i++) {
          boolean takeLeft = left >= 0 && (i % 2 == 0 || right >= count);
          order[i] = takeLeft ? left-- : right++;
        }
      } else if (mode == ObfuscateMode.RANDOM) {
        for (int i = count - 1; i > 0; i--) {
          int j = random.nextInt(i + 1);
          int swap = order[i];
          order[i] = order[j];
          order[j] = swap;
        }
      }
      return order;
    }

    int typedGlyphs(float local) {
      if (typeTimes == null) {
        return glyphs == null ? 0 : glyphs.size();
      }
      int count = 0;
      while (count < typeTimes.length && typeTimes[count] <= local + 1e-4f) {
        count++;
      }
      return count;
    }

    private boolean[] hidden(float local) {
      if (revealOrder == null) {
        return null;
      }
      boolean[] hidden = new boolean[glyphs.size()];
      int revealed =
          message.obfuscateMode == ObfuscateMode.FULL
              ? 0
              : (int) (local * 20 * message.obfuscateSpeed + 1e-4f);
      for (int i = Math.max(0, revealed); i < revealOrder.length; i++) {
        hidden[revealOrder[i]] = true;
      }
      return hidden;
    }

    /** Animated scale at {@code now}, limited so that a bad timeline cannot break the frame. */
    float size(float now, boolean animate) {
      float size = message.size;
      if (animate && message.animated) {
        size =
            message.timeline.value(
                Track.SIZE, size, Math.max(0, now - start), message.duration - start);
      }
      return limit(size, MAX_SCALE);
    }

    private static float limit(float value, float max) {
      return Float.isNaN(value) ? 0 : Math.max(-max, Math.min(max, value));
    }

    void draw(
        GuiRenderer r,
        float now,
        boolean animate,
        float blockWidth,
        float blockHeight,
        float rootSize,
        int screenWidth,
        int screenHeight) {
      Message m = message;
      float local = animate ? now - start : 0;
      if (animate && local < 0) {
        return;
      }
      boolean anim = animate && m.animated;
      float length = m.duration - start;
      float x = m.effectiveX();
      float y = m.effectiveY();
      float size = m.size;
      float rotationX = m.rotationX;
      float rotationY = m.rotationY;
      float rotationZ = m.rotationZ;
      float alpha = 1;
      int color = m.color;
      if (anim) {
        Timeline t = m.timeline;
        x = t.value(Track.X, x, local, length);
        y = t.value(Track.Y, y, local, length);
        size = t.value(Track.SIZE, size, local, length);
        rotationX = t.value(Track.ROTATION_X, rotationX, local, length);
        rotationY = t.value(Track.ROTATION_Y, rotationY, local, length);
        rotationZ = t.value(Track.ROTATION_Z, rotationZ, local, length);
        alpha = Math.max(0, Math.min(1, t.value(Track.ALPHA, 1, local, length)));
        color = t.colorValue(color, local, length);
      }
      x = limit(x, MAX_OFFSET);
      y = limit(y, MAX_OFFSET);
      size = limit(size, MAX_SCALE);
      rotationX = limit(rotationX, MAX_OFFSET);
      rotationY = limit(rotationY, MAX_OFFSET);
      rotationZ = limit(rotationZ, MAX_OFFSET);
      if (size <= 0) {
        return;
      }
      int typed = anim && m.typewriter ? typedGlyphs(local) : glyphs.size();
      if (anim && m.typewriter) {
        playSound(typed);
      }
      int argb = withAlpha(color, (color >>> 24) / 255f * alpha);

      if (m.background) {
        r.push();
        pose(
            r,
            new MessagePose.Frame(
                x, y, size, rotationX, rotationY, rotationZ, blockWidth, blockHeight),
            blockWidth * size,
            blockHeight * rootSize,
            screenWidth,
            screenHeight);
        background(r, Math.round(blockWidth), Math.round(blockHeight), alpha, now);
        r.pop();
      }

      boolean[] hidden = anim ? hidden(local) : null;
      for (int i = 0; i < lines.size(); i++) {
        TextBlock.Line line = lines.get(i);
        int end = Math.min(line.end, typed);
        if (end <= line.start) {
          continue;
        }
        GuiText text = TextBlock.text(glyphs, line.start, end, line.start, hidden);
        float lineWidth = lineWidths[i];
        // A centred line is placed by its own width, typed left aligned text by the block width.
        float boxWidth = lineWidth * size;
        if (anim && m.typewriter) {
          // Typed text keeps its place: left aligned to the block, unless it must stay centred.
          lineWidth = m.typewriterCentered ? r.textWidth(text) : blockWidth;
          boxWidth = lineWidth * (m.typewriterCentered ? size : rootSize);
        }
        // Below alpha 4 vanilla draws text opaque.
        if ((argb >>> 24) < 4 && m.lineRenderer == null) {
          continue;
        }
        r.push();
        pose(
            r,
            new MessagePose.Frame(
                x, y, size, rotationX, rotationY, rotationZ, lineWidth, blockHeight),
            boxWidth,
            blockHeight * rootSize,
            screenWidth,
            screenHeight);
        if (m.lineRenderer != null) {
          m.lineRenderer.render(m, r, text, i * 10, argb);
        } else {
          r.text(text, 0, i * 10, argb, m.shadow);
        }
        r.pop();
      }
    }

    private void playSound(int typed) {
      if (typed <= soundedGlyphs) {
        return;
      }
      soundedGlyphs = typed;
      int cp = glyphs.get(typed - 1).codePoint;
      if (message.sound != TypingSound.NONE && cp != ' ' && cp != ',' && cp != '.' && cp != '\n') {
        Gui.backend().playSound(message.sound.id(), Messages.soundVolume(), 1f);
      }
    }

    /**
     * @param boxWidth on screen width of the box that the anchor places
     * @param boxHeight on screen height of that box
     */
    private void pose(
        GuiRenderer r,
        MessagePose.Frame f,
        float boxWidth,
        float boxHeight,
        int screenWidth,
        int screenHeight) {
      if (message.pose != null) {
        message.pose.apply(message, r, f);
        return;
      }
      OverlayAnchor anchor = message.anchor;
      OverlayAnchor align = message.align;
      int column = anchor.ordinal() % 3;
      int row = anchor.ordinal() / 3;
      int alignColumn = align.ordinal() % 3;
      int alignRow = align.ordinal() / 3;
      float w = boxWidth;
      float h = boxHeight;
      // Text that touches an edge keeps a 6 pixel margin.
      float left =
          (screenWidth - w) * column / 2f
              + (alignColumn - 1) * w / 2f
              + f.x
              - 6 * (column - alignColumn);
      float top =
          (screenHeight - h) * row / 2f + (alignRow - 1) * h / 2f + f.y - 6 * (row - alignRow);
      r.translate(left, top);
      r.scale(f.size, f.size);
      if (f.rotationX != 0 || f.rotationY != 0 || f.rotationZ != 0) {
        r.translate(f.width / 2f, f.height / 2f);
        r.rotate((float) Math.toRadians(f.rotationZ));
        r.scale(
            (float) Math.cos(Math.toRadians(f.rotationY)),
            (float) Math.cos(Math.toRadians(f.rotationX)));
        r.translate(-f.width / 2f, -f.height / 2f);
      }
    }

    private void background(GuiRenderer r, int width, int height, float alpha, float now) {
      float fade = 0.75f * alpha * ((message.color >>> 24) / 255f);
      int fill = withAlpha(message.backgroundColor, (message.backgroundColor >>> 24) / 255f * fade);
      int top = message.borderTopColor;
      int bottom = message.borderBottomColor;
      if (message.rainbowSpeed >= 0) {
        // 20 ticks per second, 20 colour steps per tick at speed 1, 1536 steps per cycle
        top = bottom = rainbow(now * 400 * message.rainbowSpeed);
      }
      top = withAlpha(top, (top >>> 24) / 255f * fade);
      bottom = withAlpha(bottom, (bottom >>> 24) / 255f * fade);

      // The same shape as a vanilla item tooltip: a box with the four corner pixels missing.
      r.fill(-3, -5, width + 3, -4, fill);
      r.fill(-3, height + 3, width + 3, height + 4, fill);
      r.fill(-3, -4, width + 3, height + 3, fill);
      r.fill(-4, -4, -3, height + 3, fill);
      r.fill(width + 3, -4, width + 4, height + 3, fill);

      r.gradient(-3, -3, -2, height + 2, top, bottom);
      r.gradient(width + 2, -3, width + 3, height + 2, top, bottom);
      r.fill(-3, -4, width + 3, -3, top);
      r.fill(-3, height + 2, width + 3, height + 3, bottom);
    }
  }

  static int rainbow(float step) {
    float hue = (step % 1536) / 256f;
    int phase = (int) hue;
    int rise = Math.min(255, (int) ((hue - phase) * 256));
    int fall = 255 - rise;
    int r;
    int g;
    int b;
    switch (phase) {
      case 0:
        r = 255;
        g = rise;
        b = 0;
        break;
      case 1:
        r = fall;
        g = 255;
        b = 0;
        break;
      case 2:
        r = 0;
        g = 255;
        b = rise;
        break;
      case 3:
        r = 0;
        g = fall;
        b = 255;
        break;
      case 4:
        r = rise;
        g = 0;
        b = 255;
        break;
      default:
        r = 255;
        g = 0;
        b = fall;
        break;
    }
    return 0xFF000000 | r << 16 | g << 8 | b;
  }

  private static int withAlpha(int argb, float alpha) {
    int a = Math.max(0, Math.min(255, Math.round(alpha * 255)));
    return (argb & 0xFFFFFF) | a << 24;
  }
}
