package dev.xdpxi.xdlib.api.v7.particle;

/** A sphere that a moving spiral of particles draws over time. */
public final class AnimatedSphereEffect extends FluentEffect<AnimatedSphereEffect> {
  private int particles = 150;
  private int particlesPerTick = 10;
  private double radius = 1;
  private double factorX = 1;
  private double factorY = 1;
  private double factorZ = 1;

  public AnimatedSphereEffect(Object world, Object particle, Object origin) {
    super(world, particle, origin);
  }

  /** Particles of one complete sphere, from pole to pole. Default 150. */
  public AnimatedSphereEffect particles(int particles) {
    this.particles = atLeast(particles, 1, "particles");
    return this;
  }

  /** Animation speed: particles of each frame. Default 10. */
  public AnimatedSphereEffect particlesPerTick(int particles) {
    this.particlesPerTick = atLeast(particles, 0, "particlesPerTick");
    return this;
  }

  public AnimatedSphereEffect radius(double radius) {
    this.radius = radius;
    return this;
  }

  /** Stretches the sphere. (1, 2, 1) is a vertical oval. */
  public AnimatedSphereEffect stretch(double x, double y, double z) {
    this.factorX = x;
    this.factorY = y;
    this.factorZ = z;
    return this;
  }

  public int particles() {
    return particles;
  }

  public int particlesPerTick() {
    return particlesPerTick;
  }

  public double radius() {
    return radius;
  }

  public Vec3 stretch() {
    return new Vec3(factorX, factorY, factorZ);
  }

  @Override
  void render(Emitter out, int number) {
    long first = (long) number * particlesPerTick;
    for (int i = 0; i < particlesPerTick; i++) {
      double t = Math.PI / particles * (first + i + 1);
      double r = Math.sin(t) * radius;
      double s = 2 * Math.PI * t;
      if (!out.emit(
          factorX * r * Math.cos(s), factorY * radius * Math.cos(t), factorZ * r * Math.sin(s))) {
        return;
      }
    }
  }
}
