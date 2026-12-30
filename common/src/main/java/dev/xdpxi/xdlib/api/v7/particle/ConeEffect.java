package dev.xdpxi.xdlib.api.v7.particle;

import java.util.concurrent.ThreadLocalRandom;

/**
 * A cone that spiral strands draw over time. The apex is at the origin and the cone opens along the
 * facing direction (default south). Use {@code facing(0, -90)} for a cone that opens upward.
 */
public final class ConeEffect extends FluentEffect<ConeEffect> {
  private int particles = 10;
  private int points = 180;
  private double lengthGrow = 0.05;
  private double radiusGrow = 0.006;
  private double height;
  private double radius;
  private double angleStep = 11.25;
  private double startAngle;
  private boolean randomize;
  private boolean filled;
  private int strands = 1;
  private boolean flipped;
  private boolean inverted;
  private boolean drawCenterAxis;
  private boolean drawFinishPoint;
  private Object secondaryParticle;

  private int randomCone = -1;
  private double randomAngle;

  public ConeEffect(Object world, Object particle, Object origin) {
    super(world, particle, origin);
  }

  /** Growth speed: points of each strand in each frame. Default 10. */
  public ConeEffect particles(int particlesPerTick) {
    this.particles = atLeast(particlesPerTick, 0, "particles");
    return this;
  }

  /** Points of each strand in one complete cone. Default 180. */
  public ConeEffect points(int points) {
    this.points = atLeast(points, 1, "points");
    return this;
  }

  public ConeEffect height(double blocks) {
    this.height = blocks;
    return this;
  }

  /** Radius at the wide end. */
  public ConeEffect radius(double blocks) {
    this.radius = blocks;
    return this;
  }

  /** Blocks of length for each point. {@link #height} replaces it. */
  public ConeEffect lengthGrow(double blocks) {
    this.lengthGrow = blocks;
    this.height = 0;
    return this;
  }

  /** Blocks of radius for each point. {@link #radius} replaces it. */
  public ConeEffect radiusGrow(double blocks) {
    this.radiusGrow = blocks;
    this.radius = 0;
    return this;
  }

  /** Degrees that a strand turns for each point. Default 11.25. */
  public ConeEffect angleStep(double degrees) {
    this.angleStep = degrees;
    return this;
  }

  /** Angle of the first point, in degrees. */
  public ConeEffect startAngle(double degrees) {
    this.startAngle = degrees;
    return this;
  }

  /** Gives each new cone a random start angle. */
  public ConeEffect randomize(boolean randomize) {
    this.randomize = randomize;
    return this;
  }

  /** Spreads the particles inside the cone instead of only on its surface. */
  public ConeEffect filled(boolean filled) {
    this.filled = filled;
    return this;
  }

  /** Number of spiral strands. */
  public ConeEffect spirals(int spirals) {
    this.strands = atLeast(spirals, 1, "spirals");
    return this;
  }

  /** Turns the cone upside down: the wide end is at the origin and the apex is at the far end. */
  public ConeEffect flipped(boolean flipped) {
    this.flipped = flipped;
    return this;
  }

  /** Draws from the wide end back to the apex. */
  public ConeEffect inverted(boolean inverted) {
    this.inverted = inverted;
    return this;
  }

  public ConeEffect drawCenterAxis(boolean draw) {
    this.drawCenterAxis = draw;
    return this;
  }

  /** Marks the far end of the axis with one particle. */
  public ConeEffect drawFinishPoint(boolean draw) {
    this.drawFinishPoint = draw;
    return this;
  }

  /** Particle of the axis and the finish point. Null uses the particle of the effect. */
  public ConeEffect secondaryParticle(Object particle) {
    this.secondaryParticle = particle;
    return this;
  }

  public int particles() {
    return particles;
  }

  public int points() {
    return points;
  }

  public double height() {
    return height > 0 ? height : lengthGrow * points;
  }

  public double radius() {
    return radius > 0 ? radius : radiusGrow * points;
  }

  public double lengthGrow() {
    return height() / points;
  }

  public double radiusGrow() {
    return radius() / points;
  }

  public double angleStep() {
    return angleStep;
  }

  public double startAngle() {
    return startAngle;
  }

  public boolean randomize() {
    return randomize;
  }

  public boolean filled() {
    return filled;
  }

  public int spirals() {
    return strands;
  }

  public boolean flipped() {
    return flipped;
  }

  public boolean inverted() {
    return inverted;
  }

  public boolean drawCenterAxis() {
    return drawCenterAxis;
  }

  public boolean drawFinishPoint() {
    return drawFinishPoint;
  }

  public Object secondaryParticle() {
    return secondaryParticle;
  }

  @Override
  void render(Emitter out, int number) {
    double length = lengthGrow();
    double width = radiusGrow();
    Vec3 end = Rotation.yawPitch(new Vec3(0, height(), 0), yaw(), pitch() + 90);
    ThreadLocalRandom random = ThreadLocalRandom.current();
    long first = (long) number * particles;
    for (int i = 0; i < particles; i++) {
      long total = first + i;
      int cone = (int) (total / (points + 1L));
      int step = (int) (total % (points + 1L));
      if (inverted) {
        step = points - step;
      }
      if (randomize && cone != randomCone) {
        randomCone = cone;
        randomAngle = random.nextDouble() * 360;
      }
      for (int strand = 0; strand < strands; strand++) {
        double angle =
            Math.toRadians(step * angleStep + startAngle + (randomize ? randomAngle : 0))
                + 2 * Math.PI * strand / strands;
        // The square root makes the filled points uniform over the disc.
        double r = step * width * (filled ? Math.sqrt(random.nextDouble()) : 1);
        Vec3 v = new Vec3(Math.cos(angle) * r, step * length, Math.sin(angle) * r);
        v = Rotation.yawPitch(v, yaw(), pitch() + 90);
        if (!out.emit(flipped ? end.subtract(v) : v)) {
          return;
        }
      }
    }
    Object other = secondaryParticle;
    if (drawCenterAxis) {
      int count = Math.max(2, particles);
      for (int i = 0; i <= count; i++) {
        if (!out.emit(end.multiply((double) i / count), other)) {
          return;
        }
      }
    }
    if (drawFinishPoint) {
      out.emit(flipped ? Vec3.ZERO : end, other);
    }
  }

  @Override
  void copied() {
    randomCone = -1;
  }
}
