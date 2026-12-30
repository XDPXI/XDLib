package dev.xdpxi.xdlib.api.v7.particle;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Text of particles. It faces yaw and pitch, so that a viewer with these angles reads it. The block
 * of lines is centred on the origin height. {@code \n} starts a new line.
 *
 * <p>The server renders the glyphs with Java fonts. A server without any installed font cannot draw
 * text.
 */
public final class TextEffect extends FluentEffect<TextEffect> {
  /** Where the lines sit, as the viewer sees it. */
  public enum Align {
    /** The origin is the left edge. */
    LEFT,
    CENTER,
    /** The origin is the right edge. */
    RIGHT
  }

  private String text;
  private Font font = new Font("SansSerif", Font.PLAIN, 10);
  private double scale = 0.2;
  private int stepX = 1;
  private int stepY = 1;
  private boolean invert;
  private Align align = Align.CENTER;
  private int lineSpacing = 1;

  private String cacheKey;
  private Font cacheFont;
  private List<Vec3> cache;

  public TextEffect(Object world, Object particle, Object origin, String text) {
    super(world, particle, origin);
    this.text = Objects.requireNonNull(text, "text");
  }

  public TextEffect text(String text) {
    this.text = Objects.requireNonNull(text, "text");
    return this;
  }

  public TextEffect font(Font font) {
    this.font = Objects.requireNonNull(font, "font");
    return this;
  }

  /** A Java font name and a size in pixels. A larger size gives more particles. */
  public TextEffect font(String name, int size) {
    return font(new Font(name, Font.PLAIN, size));
  }

  /** Blocks for each pixel of the font. Default 0.2. */
  public TextEffect scale(double blocksPerPixel) {
    this.scale = blocksPerPixel;
    return this;
  }

  /** Uses every {@code x}th column and {@code y}th row. Values above 1 damage small fonts. */
  public TextEffect step(int x, int y) {
    this.stepX = atLeast(x, 1, "stepX");
    this.stepY = atLeast(y, 1, "stepY");
    return this;
  }

  /** Fills the background and leaves the letters empty. Uses many more particles. */
  public TextEffect invert(boolean invert) {
    this.invert = invert;
    return this;
  }

  public TextEffect align(Align align) {
    this.align = Objects.requireNonNull(align, "align");
    return this;
  }

  /** Empty pixel rows between lines. Default 1. */
  public TextEffect lineSpacing(int pixels) {
    this.lineSpacing = atLeast(pixels, 0, "lineSpacing");
    return this;
  }

  public String text() {
    return text;
  }

  public Font font() {
    return font;
  }

  public double scale() {
    return scale;
  }

  public int stepX() {
    return stepX;
  }

  public int stepY() {
    return stepY;
  }

  public boolean invert() {
    return invert;
  }

  public Align align() {
    return align;
  }

  public int lineSpacing() {
    return lineSpacing;
  }

  @Override
  void render(Emitter out, int number) {
    String key =
        stepX
            + " "
            + stepY
            + " "
            + invert
            + " "
            + align
            + " "
            + lineSpacing
            + " "
            + scale
            + " "
            + yaw()
            + " "
            + pitch()
            + " "
            + particleLimit
            + "\n"
            + text;
    if (cache == null || !key.equals(cacheKey) || !font.equals(cacheFont)) {
      cacheKey = key;
      cacheFont = font;
      cache = layout();
    }
    for (Vec3 point : cache) {
      if (!out.emit(point)) {
        return;
      }
    }
  }

  private List<Vec3> layout() {
    // One more than the limit, so that a cut frame still counts as cut.
    int most = (int) Math.min(particleLimit + 1L, 1_000_000);
    List<Vec3> points = new ArrayList<>();
    List<BufferedImage> lines = new ArrayList<>();
    int height = -lineSpacing;
    for (String line : text.split("\n", -1)) {
      BufferedImage image = rasterize(line);
      lines.add(image);
      height += image.getHeight() + lineSpacing;
    }
    int top = 0;
    for (BufferedImage image : lines) {
      int width = image.getWidth();
      // +X is the left side of the viewer.
      double left = align == Align.LEFT ? 0 : align == Align.CENTER ? width / 2.0 : width;
      for (int y = 0; y < image.getHeight(); y += stepY) {
        for (int x = 0; x < width && points.size() < most; x += stepX) {
          boolean glyph = (image.getRGB(x, y) >>> 24) > 127;
          if (glyph == invert) {
            continue;
          }
          Vec3 v = new Vec3((left - x) * scale, (height / 2.0 - top - y) * scale, 0);
          points.add(Rotation.facing(v, yaw(), pitch()));
        }
      }
      top += image.getHeight() + lineSpacing;
    }
    return points;
  }

  private BufferedImage rasterize(String line) {
    BufferedImage probe = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
    Graphics2D graphics = probe.createGraphics();
    FontMetrics metrics = graphics.getFontMetrics(font);
    // A limit, so that a very long line cannot fill the memory.
    int width = Math.max(1, Math.min(4096, metrics.stringWidth(line)));
    int height = Math.max(1, Math.min(512, metrics.getAscent() + metrics.getDescent()));
    int ascent = metrics.getAscent();
    graphics.dispose();
    BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
    graphics = image.createGraphics();
    graphics.setFont(font);
    graphics.setColor(Color.BLACK);
    graphics.drawString(line, 0, ascent);
    graphics.dispose();
    return image;
  }

  @Override
  void copied() {
    cache = null;
  }
}
