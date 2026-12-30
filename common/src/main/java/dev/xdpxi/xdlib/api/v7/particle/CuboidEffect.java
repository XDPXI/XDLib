package dev.xdpxi.xdlib.api.v7.particle;

/**
 * The twelve edges of a box. Give a size with {@link #size}, where the origin is the lowest corner,
 * or give the opposite corner with {@link #target}.
 */
public final class CuboidEffect extends TargetedEffect<CuboidEffect> {
  private int particles = 8;
  private double spacing;
  private double width;
  private double height;
  private double depth;
  private double padding;
  private boolean blockSnap;

  public CuboidEffect(Object world, Object particle, Object origin) {
    super(world, particle, origin);
  }

  /** Particles of each edge. Default 8. */
  public CuboidEffect particles(int particlesPerEdge) {
    this.particles = atLeast(particlesPerEdge, 1, "particles");
    this.spacing = 0;
    return this;
  }

  /** Blocks between particles. Replaces {@link #particles(int)}. */
  public CuboidEffect spacing(double blocks) {
    this.spacing = blocks;
    return this;
  }

  /** Size along X, Y and Z. */
  public CuboidEffect size(double width, double height, double depth) {
    this.width = width;
    this.height = height;
    this.depth = depth;
    return this;
  }

  public CuboidEffect width(double width) {
    this.width = width;
    return this;
  }

  public CuboidEffect height(double height) {
    this.height = height;
    return this;
  }

  public CuboidEffect depth(double depth) {
    this.depth = depth;
    return this;
  }

  /** The two opposite corners of the box. */
  public CuboidEffect corners(Object first, Object second) {
    origin(first);
    size(0, 0, 0);
    return target(second);
  }

  /** Blocks to add on every side. */
  public CuboidEffect padding(double blocks) {
    this.padding = blocks;
    return this;
  }

  /** Aligns the box to whole blocks, so that it surrounds every block that it touches. */
  public CuboidEffect blockSnap(boolean snap) {
    this.blockSnap = snap;
    return this;
  }

  public int particles() {
    return particles;
  }

  public double spacing() {
    return spacing;
  }

  public double width() {
    return width;
  }

  public double height() {
    return height;
  }

  public double depth() {
    return depth;
  }

  public double padding() {
    return padding;
  }

  public boolean blockSnap() {
    return blockSnap;
  }

  private boolean sized() {
    return width != 0 || height != 0 || depth != 0;
  }

  @Override
  void validate() {
    super.validate();
    if (!sized() && target() == null) {
      throw new IllegalStateException("Cuboid needs size(...), a target or corners(...)");
    }
  }

  @Override
  void render(Emitter out, int number) {
    Vec3 a = currentOrigin();
    Vec3 b = sized() ? a.add(width, height, depth) : target();
    if (b == null) {
      return;
    }
    double minX = Math.min(a.x, b.x);
    double minY = Math.min(a.y, b.y);
    double minZ = Math.min(a.z, b.z);
    double maxX = Math.max(a.x, b.x);
    double maxY = Math.max(a.y, b.y);
    double maxZ = Math.max(a.z, b.z);
    if (blockSnap) {
      minX = Math.floor(minX);
      minY = Math.floor(minY);
      minZ = Math.floor(minZ);
      // Two corners name two blocks. A size names a length.
      maxX = sized() ? Math.ceil(maxX) : Math.floor(maxX) + 1;
      maxY = sized() ? Math.ceil(maxY) : Math.floor(maxY) + 1;
      maxZ = sized() ? Math.ceil(maxZ) : Math.floor(maxZ) + 1;
    }
    double x = minX - padding - a.x;
    double y = minY - padding - a.y;
    double z = minZ - padding - a.z;
    double lx = maxX - minX + padding * 2;
    double ly = maxY - minY + padding * 2;
    double lz = maxZ - minZ + padding * 2;
    int nx = count(lx);
    int ny = count(ly);
    int nz = count(lz);
    int longest = Math.max(nx, Math.max(ny, nz));
    for (int i = 0; i <= longest; i++) {
      // X edges include both ends, so the corners show. Y and Z edges skip them.
      for (int edge = 0; edge < 4; edge++) {
        double first = edge & 1;
        double second = edge >> 1;
        if (i <= nx && !out.emit(x + lx * i / nx, y + ly * first, z + lz * second)) {
          return;
        }
        if (i > 0 && i < ny && !out.emit(x + lx * first, y + ly * i / ny, z + lz * second)) {
          return;
        }
        if (i > 0 && i < nz && !out.emit(x + lx * first, y + ly * second, z + lz * i / nz)) {
          return;
        }
      }
    }
  }

  private int count(double length) {
    if (spacing <= 0) {
      return particles;
    }
    return (int) Math.max(1, Math.min(particleLimit + 1L, Math.ceil(length / spacing)));
  }
}
