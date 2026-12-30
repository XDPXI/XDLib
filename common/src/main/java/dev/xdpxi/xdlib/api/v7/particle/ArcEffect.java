package dev.xdpxi.xdlib.api.v7.particle;

/**
 * An arc, in one of two forms:
 *
 * <ul>
 *   <li>With a target: a parabola from the origin to the target that rises by {@link #height}.
 *   <li>Without a target: part of a circle of {@link #radius} around the origin, from {@link
 *       #startAngle} across {@link #angle}. The circle faces yaw and pitch.
 * </ul>
 */
public final class ArcEffect extends TargetedEffect<ArcEffect> {
  private double height = 2;
  private double radius = 1;
  private double startAngle;
  private double angle = 180;
  private int particles = 100;
  private double spacing;

  public ArcEffect(Object world, Object particle, Object origin) {
    super(world, particle, origin);
  }

  /** Height of the middle of a parabolic arc above the straight line. Default 2. */
  public ArcEffect height(double blocks) {
    this.height = blocks;
    return this;
  }

  /** Radius of a circular arc. Default 1. */
  public ArcEffect radius(double blocks) {
    this.radius = blocks;
    return this;
  }

  public ArcEffect startAngle(double degrees) {
    this.startAngle = degrees;
    return this;
  }

  /** Sweep of a circular arc. 360 is a full circle. Default 180. */
  public ArcEffect angle(double degrees) {
    this.angle = degrees;
    return this;
  }

  public ArcEffect particles(int particles) {
    this.particles = atLeast(particles, 0, "particles");
    this.spacing = 0;
    return this;
  }

  /** Blocks between particles. Replaces {@link #particles(int)}. */
  public ArcEffect spacing(double blocks) {
    this.spacing = blocks;
    return this;
  }

  public double height() {
    return height;
  }

  public double radius() {
    return radius;
  }

  public double startAngle() {
    return startAngle;
  }

  public double angle() {
    return angle;
  }

  public int particles() {
    return particles;
  }

  public double spacing() {
    return spacing;
  }

  @Override
  void render(Emitter out, int number) {
    Vec3 target = target();
    Vec3 link = target == null ? null : target.subtract(currentOrigin());
    double length = link == null ? radius * Math.toRadians(Math.abs(angle)) : link.length();
    int n = particles;
    if (spacing > 0) {
      n = (int) Math.min(particleLimit + 1L, (long) Math.ceil(length / spacing));
    }
    for (int i = 0; i < n; i++) {
      // Both ends get a particle, except where a full circle closes on itself.
      double part = n == 1 ? 0 : (double) i / (link == null && Math.abs(angle) >= 360 ? n : n - 1);
      Vec3 v;
      if (link != null) {
        double side = part * 2 - 1;
        v = link.multiply(part).add(0, height * (1 - side * side), 0);
      } else {
        double a = Math.toRadians(startAngle + angle * part);
        v = new Vec3(Math.cos(a) * radius, 0, Math.sin(a) * radius);
        v = Rotation.yawPitch(v, yaw(), pitch() + 90);
      }
      if (!out.emit(v)) {
        return;
      }
    }
  }
}
