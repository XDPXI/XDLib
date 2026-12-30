package dev.xdpxi.xdlib.api.v7.particle;

import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.Objects;

/**
 * An image of coloured dust particles, one particle for each sampled pixel. The image stands in the
 * XY plane, centred on the origin, and a viewer who looks south sees it from the front. With {@link
 * #orient} it turns to yaw and pitch.
 */
public final class ImageEffect extends FluentEffect<ImageEffect> {
  /** Axes that {@link #rotateOn} turns. */
  public enum Plane {
    X,
    Y,
    Z,
    XY,
    XZ,
    YZ,
    XYZ
  }

  private ParticleImage image;
  private int stepX = 5;
  private int stepY = 5;
  private double scale = 1.0 / 40;
  private double width;
  private boolean transparency = true;
  private int alphaThreshold = 1;
  private boolean blackAndWhite;
  private int threshold = 128;
  private boolean invertColors;
  private boolean orient;
  private int frameDelay = 5;

  // Sampled pixels of each frame: x, y and colour.
  private int[] cacheKey;
  private ParticleImage cacheImage;
  private int[][] cache;

  public ImageEffect(Object world, Object origin, ParticleImage image) {
    super(world, null, origin);
    this.image = Objects.requireNonNull(image, "image");
  }

  public ImageEffect image(ParticleImage image) {
    this.image = Objects.requireNonNull(image, "image");
    return this;
  }

  /** Uses every {@code x}th column and {@code y}th row. Default 5. Larger values cost less. */
  public ImageEffect step(int x, int y) {
    this.stepX = atLeast(x, 1, "stepX");
    this.stepY = atLeast(y, 1, "stepY");
    return this;
  }

  public ImageEffect step(int step) {
    return step(step, step);
  }

  /** Blocks for each pixel. Default 1/40. */
  public ImageEffect scale(double blocksPerPixel) {
    this.scale = blocksPerPixel;
    this.width = 0;
    return this;
  }

  /** Width of the image in blocks. Replaces {@link #scale}. */
  public ImageEffect width(double blocks) {
    this.width = blocks;
    return this;
  }

  /** True (default) draws nothing for transparent pixels. False draws them black. */
  public ImageEffect transparency(boolean transparency) {
    this.transparency = transparency;
    return this;
  }

  /** Pixels with less alpha than this (1 to 255) count as transparent. Default 1. */
  public ImageEffect alphaThreshold(int alpha) {
    this.alphaThreshold = alpha;
    return this;
  }

  public ImageEffect blackAndWhite(boolean blackAndWhite) {
    this.blackAndWhite = blackAndWhite;
    return this;
  }

  /** Brightness (0 to 255) from which a black and white pixel is white. Default 128. */
  public ImageEffect threshold(int brightness) {
    this.threshold = brightness;
    return this;
  }

  public ImageEffect invertColors(boolean invert) {
    this.invertColors = invert;
    return this;
  }

  /** Turns the image to yaw and pitch, so that a viewer with these angles sees its front. */
  public ImageEffect orient(boolean orient) {
    this.orient = orient;
    return this;
  }

  /** Spins the image on these axes with the speeds of the original library. */
  public ImageEffect rotateOn(Plane plane) {
    String axes = plane.name();
    return spin(
        axes.indexOf('X') >= 0 ? 180.0 / 200 : 0,
        axes.indexOf('Y') >= 0 ? 180.0 / 170 : 0,
        axes.indexOf('Z') >= 0 ? 180.0 / 155 : 0);
  }

  /** Ticks that each GIF frame shows. Default 5. */
  public ImageEffect frameDelay(int ticks) {
    this.frameDelay = atLeast(ticks, 1, "frameDelay");
    return this;
  }

  public ParticleImage image() {
    return image;
  }

  public int stepX() {
    return stepX;
  }

  public int stepY() {
    return stepY;
  }

  public double scale() {
    return scale;
  }

  public double width() {
    return width;
  }

  public boolean transparency() {
    return transparency;
  }

  public int alphaThreshold() {
    return alphaThreshold;
  }

  public boolean blackAndWhite() {
    return blackAndWhite;
  }

  public int threshold() {
    return threshold;
  }

  public boolean invertColors() {
    return invertColors;
  }

  public boolean orient() {
    return orient;
  }

  public int frameDelay() {
    return frameDelay;
  }

  @Override
  void validate() {
    // The colours come from the image, so no particle is necessary.
  }

  @Override
  boolean ready() {
    if (image.error() != null) {
      throw new IllegalStateException(image.error());
    }
    return image.isReady();
  }

  @Override
  void render(Emitter out, int number) {
    if (!image.isReady()) {
      return;
    }
    // Frames count ticks, so that an interval does not slow the animation.
    int index = (int) ((long) number * interval / frameDelay % image.frameCount());
    BufferedImage frame = image.frame(index);
    int[] key = {
      stepX,
      stepY,
      transparency ? 1 : 0,
      alphaThreshold,
      blackAndWhite ? 1 : 0,
      threshold,
      invertColors ? 1 : 0,
      particleLimit
    };
    if (cache == null || cacheImage != image || !Arrays.equals(key, cacheKey)) {
      cacheKey = key;
      cacheImage = image;
      cache = new int[image.frameCount()][];
    }
    if (cache[index] == null) {
      cache[index] = sample(frame);
    }
    double perPixel = width > 0 ? width / frame.getWidth() : scale;
    int[] pixels = cache[index];
    for (int i = 0; i < pixels.length; i += 3) {
      Vec3 v =
          new Vec3(
              (frame.getWidth() / 2.0 - pixels[i]) * perPixel,
              (frame.getHeight() / 2.0 - pixels[i + 1]) * perPixel,
              0);
      if (orient) {
        v = Rotation.facing(v, yaw(), pitch());
      }
      if (!out.emit(v, Dust.of(pixels[i + 2], particleSize))) {
        return;
      }
    }
  }

  private int[] sample(BufferedImage frame) {
    int columns = (frame.getWidth() + stepX - 1) / stepX;
    int rows = (frame.getHeight() + stepY - 1) / stepY;
    // One more than the limit, so that a cut frame still counts as cut.
    int most = (int) Math.min((long) columns * rows, Math.min(particleLimit + 1L, 1_000_000));
    int[] pixels = new int[most * 3];
    int size = 0;
    for (int y = 0; y < frame.getHeight() && size < pixels.length; y += stepY) {
      for (int x = 0; x < frame.getWidth() && size < pixels.length; x += stepX) {
        int argb = frame.getRGB(x, y);
        boolean clear = (argb >>> 24) < alphaThreshold;
        if (clear && transparency) {
          continue;
        }
        pixels[size++] = x;
        pixels[size++] = y;
        pixels[size++] = colour(clear ? 0 : argb & 0xFFFFFF);
      }
    }
    return size == pixels.length ? pixels : Arrays.copyOf(pixels, size);
  }

  private int colour(int rgb) {
    if (blackAndWhite) {
      int brightness =
          (((rgb >> 16) & 0xFF) * 299 + ((rgb >> 8) & 0xFF) * 587 + (rgb & 0xFF) * 114) / 1000;
      rgb = brightness < threshold ? 0 : 0xFFFFFF;
    }
    return invertColors ? 0xFFFFFF - rgb : rgb;
  }

  @Override
  void copied() {
    cache = null;
  }
}
