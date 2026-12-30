package dev.xdpxi.xdlib.api.v7.particle;

/**
 * A straight or zig zag line. It ends at the target, or with {@link #length} it follows yaw and
 * pitch.
 */
public final class LineEffect extends TargetedEffect<LineEffect> {
  private int particles = 100;
  private double spacing;
  private double length;
  private double maxLength;
  private boolean zigZag;
  private int zigZags = 10;
  private Vec3 zigZagOffset = new Vec3(0, 0.1, 0);
  private Vec3 zigZagRelativeOffset = Vec3.ZERO;
  private ParticleEffectAnimation effectAtEnd;

  public LineEffect(Object world, Object particle, Object origin) {
    super(world, particle, origin);
  }

  public LineEffect particles(int particles) {
    this.particles = atLeast(particles, 0, "particles");
    this.spacing = 0;
    return this;
  }

  /** Blocks between particles. Replaces {@link #particles(int)}. */
  public LineEffect spacing(double blocks) {
    this.spacing = blocks;
    return this;
  }

  /** A length above 0 draws along yaw and pitch and ignores the target. */
  public LineEffect length(double blocks) {
    this.length = blocks;
    return this;
  }

  /** Cuts a longer line to this length. 0 means no limit. */
  public LineEffect maxLength(double blocks) {
    this.maxLength = blocks;
    return this;
  }

  public LineEffect zigZag(boolean zigZag) {
    this.zigZag = zigZag;
    return this;
  }

  /** Number of zig zags. Setting it also turns zig zag on. */
  public LineEffect zigZags(int count) {
    this.zigZags = atLeast(count, 1, "zigZags");
    this.zigZag = true;
    return this;
  }

  /** Step of each zig zag particle, in world axes. */
  public LineEffect zigZagOffset(Vec3 offset) {
    this.zigZagOffset = offset;
    return this;
  }

  /** Step of each zig zag particle, relative to yaw and pitch. */
  public LineEffect zigZagRelativeOffset(Vec3 offset) {
    this.zigZagRelativeOffset = offset;
    return this;
  }

  /** Draws this effect at the end of the line, each frame. Its own duration does not apply. */
  public LineEffect effectAtEnd(ParticleEffectAnimation effect) {
    this.effectAtEnd = effect;
    return this;
  }

  public int particles() {
    return particles;
  }

  public double spacing() {
    return spacing;
  }

  public double length() {
    return length;
  }

  public double maxLength() {
    return maxLength;
  }

  public boolean zigZag() {
    return zigZag;
  }

  public int zigZags() {
    return zigZags;
  }

  public Vec3 zigZagOffset() {
    return zigZagOffset;
  }

  public Vec3 zigZagRelativeOffset() {
    return zigZagRelativeOffset;
  }

  public ParticleEffectAnimation effectAtEnd() {
    return effectAtEnd;
  }

  @Override
  void validate() {
    super.validate();
    if (length <= 0 && target() == null) {
      throw new IllegalStateException("Line needs a target or a length");
    }
    for (ParticleEffectAnimation at = effectAtEnd; at != null; ) {
      if (at == this) {
        throw new IllegalStateException("A line cannot contain itself");
      }
      at.validate();
      at = at instanceof LineEffect ? ((LineEffect) at).effectAtEnd : null;
    }
  }

  @Override
  void render(Emitter out, int number) {
    Vec3 origin = currentOrigin();
    Vec3 link;
    if (length > 0) {
      link = Rotation.direction(yaw(), pitch()).multiply(length);
    } else if (target() != null) {
      link = target().subtract(origin);
    } else {
      return;
    }
    double size = link.length();
    if (maxLength > 0) {
      size = Math.min(size, maxLength);
    }
    int n = particles;
    if (spacing > 0) {
      n = (int) Math.min(particleLimit + 1L, (long) Math.ceil(size / spacing));
    }
    Vec3 end = link.normalize().multiply(size);
    if (n > 0) {
      Vec3 step = end.multiply(1.0 / n);
      Vec3 at = Vec3.ZERO.subtract(step);
      Vec3 relative = Rotation.yawPitch(zigZagRelativeOffset, yaw(), pitch()).add(zigZagOffset);
      int perZag = Math.max(1, n / zigZags);
      boolean zag = false;
      for (int i = 0, inZag = 0; i < n; i++, inZag++) {
        if (zigZag) {
          at = zag ? at.add(relative) : at.subtract(relative);
          if (inZag >= perZag) {
            zag = !zag;
            inZag = 0;
          }
        }
        at = at.add(step);
        if (!out.emit(at)) {
          break;
        }
      }
    }
    if (effectAtEnd != null) {
      effectAtEnd.drawInside(this, origin.add(end), number);
    }
  }
}
