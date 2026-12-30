package dev.xdpxi.xdlib.api.v7.particle;

import java.util.concurrent.ThreadLocalRandom;

/** A sphere or half sphere surface. */
public final class SphereEffect extends FluentEffect<SphereEffect> {
  /** How the particles lie on the surface. */
  public enum Distribution {
    /** New uniform random points each frame. */
    RANDOM,
    /** Fixed, evenly spaced points (Fibonacci lattice). */
    EVEN
  }

  private double radius = 0.6;
  private int particles = 50;
  private double density;
  private double radiusIncrease;
  private int particleIncrease;
  private boolean halfSphere;
  private boolean inverted;
  private double factorX = 1;
  private double factorY = 1;
  private double factorZ = 1;
  private Distribution distribution = Distribution.RANDOM;

  private Vec3[] even;

  public SphereEffect(Object world, Object particle, Object origin) {
    super(world, particle, origin);
  }

  public SphereEffect radius(double radius) {
    this.radius = radius;
    return this;
  }

  public SphereEffect particles(int particles) {
    this.particles = atLeast(particles, 0, "particles");
    this.density = 0;
    return this;
  }

  /** Particles for each square block of surface. Replaces {@link #particles(int)}. */
  public SphereEffect density(double perSquareBlock) {
    this.density = perSquareBlock;
    return this;
  }

  /** Blocks that the radius grows each frame. A negative value shrinks it. */
  public SphereEffect radiusIncrease(double blocks) {
    this.radiusIncrease = blocks;
    return this;
  }

  /** Particles to add each frame. */
  public SphereEffect particleIncrease(int particles) {
    this.particleIncrease = particles;
    return this;
  }

  public SphereEffect halfSphere(boolean half) {
    this.halfSphere = half;
    return this;
  }

  /** With {@link #halfSphere}, draws the bottom half. */
  public SphereEffect inverted(boolean inverted) {
    this.inverted = inverted;
    return this;
  }

  /** Stretches the sphere. (1, 2, 1) is a vertical oval. */
  public SphereEffect stretch(double x, double y, double z) {
    this.factorX = x;
    this.factorY = y;
    this.factorZ = z;
    return this;
  }

  public SphereEffect distribution(Distribution distribution) {
    this.distribution = distribution;
    return this;
  }

  public double radius() {
    return radius;
  }

  public int particles() {
    return particles;
  }

  public double density() {
    return density;
  }

  public double radiusIncrease() {
    return radiusIncrease;
  }

  public int particleIncrease() {
    return particleIncrease;
  }

  public boolean halfSphere() {
    return halfSphere;
  }

  public boolean inverted() {
    return inverted;
  }

  public Vec3 stretch() {
    return new Vec3(factorX, factorY, factorZ);
  }

  public Distribution distribution() {
    return distribution;
  }

  @Override
  void render(Emitter out, int number) {
    double growth = (number + 1) * animationSpeed;
    double r = Math.max(0, radius + radiusIncrease * (radiusIncrease == 0 ? 0 : growth));
    long count;
    if (density > 0) {
      count = Math.round(density * 4 * Math.PI * r * r * (halfSphere ? 0.5 : 1));
    } else {
      count = particles + (long) particleIncrease * (number + 1);
    }
    // More points than the limit can never show, so never compute them.
    int n = (int) Math.max(0, Math.min(count, particleLimit + 1L));
    if (distribution == Distribution.EVEN) {
      if (even == null || even.length != n) {
        even = lattice(n);
      }
    }
    ThreadLocalRandom random = ThreadLocalRandom.current();
    for (int i = 0; i < n; i++) {
      Vec3 unit =
          distribution == Distribution.EVEN
              ? even[i]
              : unit(random.nextDouble() * 2 - 1, random.nextDouble() * 2 * Math.PI);
      double y = unit.y;
      if (halfSphere) {
        y = inverted ? -Math.abs(y) : Math.abs(y);
      }
      if (!out.emit(unit.x * r * factorX, y * r * factorY, unit.z * r * factorZ)) {
        return;
      }
    }
  }

  private static Vec3 unit(double height, double angle) {
    double flat = Math.sqrt(Math.max(0, 1 - height * height));
    return new Vec3(flat * Math.cos(angle), height, flat * Math.sin(angle));
  }

  private static Vec3[] lattice(int n) {
    Vec3[] points = new Vec3[n];
    double golden = Math.PI * (3 - Math.sqrt(5));
    for (int i = 0; i < n; i++) {
      points[i] = unit(1 - 2 * (i + 0.5) / n, golden * i);
    }
    return points;
  }

  @Override
  void copied() {
    even = null;
  }
}
