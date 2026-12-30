package dev.xdpxi.xdlib.api.v7.particle;

/**
 * A circle that draws itself point by point and turns in all three axes. It faces yaw and pitch. A
 * {@link #radiusGrow} other than 0 grows or shrinks it, which makes spirals.
 */
public final class AnimatedCircleEffect extends FluentEffect<AnimatedCircleEffect> {
  private double radius = 0.4;
  private double radiusGrow;
  private double maxAngle = 360;
  private int particles = 20;
  private boolean wholeCircle;
  private boolean resetCircle;
  private double tiltX;
  private double tiltY;
  private double tiltZ;

  public AnimatedCircleEffect(Object world, Object particle, Object origin) {
    super(world, particle, origin);
    spin(180.0 / 200, 180.0 / 170, 180.0 / 155);
  }

  public AnimatedCircleEffect radius(double radius) {
    this.radius = radius;
    return this;
  }

  /** Blocks that the radius changes each frame. A negative value shrinks the circle to nothing. */
  public AnimatedCircleEffect radiusGrow(double blocks) {
    this.radiusGrow = blocks;
    return this;
  }

  /** Sweep in degrees. Less than 360 draws a partial circle. */
  public AnimatedCircleEffect maxAngle(double degrees) {
    this.maxAngle = degrees;
    return this;
  }

  /** Points of one circle. Default 20. */
  public AnimatedCircleEffect particles(int particles) {
    this.particles = atLeast(particles, 1, "particles");
    return this;
  }

  /** Draws all points in every frame instead of one point for each frame. */
  public AnimatedCircleEffect wholeCircle(boolean whole) {
    this.wholeCircle = whole;
    return this;
  }

  /** Starts every frame at the first point. */
  public AnimatedCircleEffect resetCircle(boolean reset) {
    this.resetCircle = reset;
    return this;
  }

  /** False stops the spin. */
  public AnimatedCircleEffect enableRotation(boolean enable) {
    return enable ? spin(180.0 / 200, 180.0 / 170, 180.0 / 155) : spin(0, 0, 0);
  }

  /** Rotation of the circle before it turns to yaw and pitch, in degrees. */
  public AnimatedCircleEffect tilt(double x, double y, double z) {
    this.tiltX = x;
    this.tiltY = y;
    this.tiltZ = z;
    return this;
  }

  public double radius() {
    return radius;
  }

  public double radiusGrow() {
    return radiusGrow;
  }

  public double maxAngle() {
    return maxAngle;
  }

  public int particles() {
    return particles;
  }

  public boolean wholeCircle() {
    return wholeCircle;
  }

  public boolean resetCircle() {
    return resetCircle;
  }

  public Vec3 tilt() {
    return new Vec3(tiltX, tiltY, tiltZ);
  }

  @Override
  void render(Emitter out, int number) {
    double r = radius + (radiusGrow == 0 ? 0 : radiusGrow * number * animationSpeed);
    if (r < 0) {
      return;
    }
    int steps = wholeCircle ? (int) Math.min(particles, particleLimit + 1L) : 1;
    double increment = Math.toRadians(maxAngle) / particles;
    long first = resetCircle ? 0 : (long) number * steps;
    for (int i = 0; i < steps; i++) {
      double angle = (first + i) * increment;
      Vec3 v = new Vec3(Math.cos(angle) * r, 0, Math.sin(angle) * r);
      v = Rotation.xyz(v, Math.toRadians(tiltX), Math.toRadians(tiltY), Math.toRadians(tiltZ));
      if (!out.emit(Rotation.yawPitch(v, yaw(), pitch() + 90))) {
        return;
      }
    }
  }
}
