package dev.xdpxi.xdlib.api.v7.particle;

import java.util.Arrays;

/**
 * A torus. Its hole faces the facing direction: with the default yaw and pitch it stands upright.
 * Use {@code pitch(-90)} for a flat donut.
 */
public final class DonutEffect extends FluentEffect<DonutEffect> {
  private int particlesPerCircle = 10;
  private int circles = 36;
  private double majorRadius = 2;
  private double minorRadius = 0.5;
  private double density;
  private double majorRadiusIncrease;
  private double minorRadiusIncrease;
  private int particlesPerCircleIncrease;
  private int circlesIncrease;
  private int particlesPerCircleEvery = 20;
  private int circlesEvery = 20;

  private double[] cacheKey;
  private Vec3[] cache;

  public DonutEffect(Object world, Object particle, Object origin) {
    super(world, particle, origin);
  }

  /** Radius from the centre of the donut to the centre of the tube. Default 2. */
  public DonutEffect majorRadius(double blocks) {
    this.majorRadius = blocks;
    return this;
  }

  /** Radius of the tube. Default 0.5. */
  public DonutEffect minorRadius(double blocks) {
    this.minorRadius = blocks;
    return this;
  }

  /** Number of tube circles around the donut. Default 36. */
  public DonutEffect circles(int circles) {
    this.circles = atLeast(circles, 0, "circles");
    this.density = 0;
    return this;
  }

  /** Particles of each tube circle. Default 10. */
  public DonutEffect particlesPerCircle(int particles) {
    this.particlesPerCircle = atLeast(particles, 0, "particlesPerCircle");
    this.density = 0;
    return this;
  }

  /** Total particles, shared between the circles. */
  public DonutEffect particles(int total) {
    atLeast(total, 0, "particles");
    this.density = 0;
    this.circles = total == 0 ? 0 : Math.max(1, total / Math.max(1, particlesPerCircle));
    return this;
  }

  /** Particles for each square block of surface. Replaces circle and particle counts. */
  public DonutEffect density(double perSquareBlock) {
    this.density = perSquareBlock;
    return this;
  }

  public DonutEffect majorRadiusIncrease(double blocksPerFrame) {
    this.majorRadiusIncrease = blocksPerFrame;
    return this;
  }

  public DonutEffect minorRadiusIncrease(double blocksPerFrame) {
    this.minorRadiusIncrease = blocksPerFrame;
    return this;
  }

  /** Adds {@code particles} to each circle every {@code everyFrames} frames. */
  public DonutEffect particlesPerCircleIncrease(int particles, int everyFrames) {
    this.particlesPerCircleIncrease = particles;
    this.particlesPerCircleEvery = atLeast(everyFrames, 1, "everyFrames");
    return this;
  }

  /** Adds {@code circles} every {@code everyFrames} frames. */
  public DonutEffect circlesIncrease(int circles, int everyFrames) {
    this.circlesIncrease = circles;
    this.circlesEvery = atLeast(everyFrames, 1, "everyFrames");
    return this;
  }

  public double majorRadius() {
    return majorRadius;
  }

  public double minorRadius() {
    return minorRadius;
  }

  public int circles() {
    return circles;
  }

  public int particlesPerCircle() {
    return particlesPerCircle;
  }

  public double density() {
    return density;
  }

  public double majorRadiusIncrease() {
    return majorRadiusIncrease;
  }

  public double minorRadiusIncrease() {
    return minorRadiusIncrease;
  }

  public int particlesPerCircleIncrease() {
    return particlesPerCircleIncrease;
  }

  public int circlesIncrease() {
    return circlesIncrease;
  }

  @Override
  void render(Emitter out, int number) {
    double growth = (number + 1) * animationSpeed;
    double major = majorRadius + (majorRadiusIncrease == 0 ? 0 : majorRadiusIncrease * growth);
    double minor = minorRadius + (minorRadiusIncrease == 0 ? 0 : minorRadiusIncrease * growth);
    long ring = particlesPerCircle;
    long count = circles;
    if (density > 0) {
      ring = Math.max(3, Math.round(2 * Math.PI * Math.abs(minor) * Math.sqrt(density)));
      count = Math.max(3, Math.round(2 * Math.PI * Math.abs(major) * Math.sqrt(density)));
    } else {
      ring += (long) particlesPerCircleIncrease * (number / particlesPerCircleEvery + 1);
      count += (long) circlesIncrease * (number / circlesEvery + 1);
    }
    long most = particleLimit + 1L;
    int perCircle = (int) Math.max(0, Math.min(ring, most));
    int circleCount = (int) Math.max(0, Math.min(count, most));
    double[] key = {major, minor, perCircle, circleCount, yaw(), pitch(), particleLimit};
    if (cache == null || !Arrays.equals(key, cacheKey)) {
      cacheKey = key;
      cache = points(major, minor, circleCount, perCircle, (int) Math.min(most, 1_000_000));
    }
    for (Vec3 point : cache) {
      if (!out.emit(point)) {
        return;
      }
    }
  }

  private Vec3[] points(double major, double minor, int circleCount, int perCircle, int most) {
    Vec3[] points = new Vec3[(int) Math.min((long) circleCount * perCircle, most)];
    for (int n = 0; n < points.length; n++) {
      double theta = 2 * Math.PI * (n / perCircle) / circleCount;
      double phi = 2 * Math.PI * (n % perCircle) / perCircle;
      double r = major + minor * Math.cos(phi);
      Vec3 v = new Vec3(r * Math.cos(theta), r * Math.sin(theta), minor * Math.sin(phi));
      points[n] = Rotation.facing(v, yaw(), pitch());
    }
    return points;
  }

  @Override
  void copied() {
    cache = null;
  }
}
