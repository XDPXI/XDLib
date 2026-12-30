package dev.xdpxi.xdlib.api.v7.particle;

/**
 * Rotating helices that grow along the facing direction. The default direction is south. Use {@code
 * facing(0, -90)} for an upright vortex.
 */
public final class VortexEffect extends FluentEffect<VortexEffect> {
  private double radius = 2;
  private double radiusGrow;
  private double startRange;
  private double lengthGrow = 0.05;
  private double height;
  private double angleStep = 11.25;
  private int stepsPerTick = 3;
  private int strands = 4;
  private boolean clockwise;
  private boolean flipped;
  private boolean inverted;

  public VortexEffect(Object world, Object particle, Object origin) {
    super(world, particle, origin);
  }

  public VortexEffect radius(double radius) {
    this.radius = radius;
    return this;
  }

  /** Blocks that the radius grows each step. */
  public VortexEffect radiusGrow(double blocks) {
    this.radiusGrow = blocks;
    return this;
  }

  /** Distance from the origin to the first step. */
  public VortexEffect startRange(double blocks) {
    this.startRange = blocks;
    return this;
  }

  /** Blocks that the vortex gets longer each step. Default 0.05. */
  public VortexEffect lengthGrow(double blocks) {
    this.lengthGrow = blocks;
    this.height = 0;
    return this;
  }

  /** Total length at the end of the duration. Replaces {@link #lengthGrow}. */
  public VortexEffect height(double blocks) {
    this.height = blocks;
    return this;
  }

  /** Rotation speed: degrees that the helices turn each step. Default 11.25. */
  public VortexEffect angleStep(double degrees) {
    this.angleStep = degrees;
    return this;
  }

  /** Vertical speed: steps of each frame. Default 3. */
  public VortexEffect stepsPerTick(int steps) {
    this.stepsPerTick = atLeast(steps, 1, "stepsPerTick");
    return this;
  }

  /** Number of helices. Default 4. */
  public VortexEffect strands(int strands) {
    this.strands = atLeast(strands, 1, "strands");
    return this;
  }

  public VortexEffect clockwise(boolean clockwise) {
    this.clockwise = clockwise;
    return this;
  }

  /** Mirrors the shape: it starts at the far end and grows toward the origin. */
  public VortexEffect flipped(boolean flipped) {
    this.flipped = flipped;
    return this;
  }

  /** Draws the steps in reverse order, from the far end to the origin. */
  public VortexEffect inverted(boolean inverted) {
    this.inverted = inverted;
    return this;
  }

  public double radius() {
    return radius;
  }

  public double radiusGrow() {
    return radiusGrow;
  }

  public double startRange() {
    return startRange;
  }

  public double lengthGrow() {
    return height > 0 ? height / totalSteps() : lengthGrow;
  }

  public double height() {
    return height > 0 ? height : lengthGrow * totalSteps();
  }

  public double angleStep() {
    return angleStep;
  }

  public int stepsPerTick() {
    return stepsPerTick;
  }

  public int strands() {
    return strands;
  }

  public boolean clockwise() {
    return clockwise;
  }

  public boolean flipped() {
    return flipped;
  }

  public boolean inverted() {
    return inverted;
  }

  private long totalSteps() {
    return Math.max(1, (long) ((duration + interval - 1) / interval) * stepsPerTick);
  }

  @Override
  void render(Emitter out, int number) {
    double length = lengthGrow();
    long total = totalSteps();
    Vec3 end =
        flipped
            ? Rotation.yawPitch(new Vec3(0, startRange + total * length, 0), yaw(), pitch() + 90)
            : Vec3.ZERO;
    for (int i = 0; i < stepsPerTick; i++) {
      long step = (long) number * stepsPerTick + i;
      if (inverted) {
        step = total - 1 - step % total;
      }
      double r = radius + step * radiusGrow;
      for (int strand = 0; strand < strands; strand++) {
        double angle =
            step * Math.toRadians(clockwise ? -angleStep : angleStep)
                + 2 * Math.PI * strand / strands;
        Vec3 v = new Vec3(Math.cos(angle) * r, startRange + step * length, Math.sin(angle) * r);
        v = Rotation.yawPitch(v, yaw(), pitch() + 90);
        if (!out.emit(flipped ? end.subtract(v) : v)) {
          return;
        }
      }
    }
  }
}
