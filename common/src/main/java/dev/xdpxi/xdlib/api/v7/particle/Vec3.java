package dev.xdpxi.xdlib.api.v7.particle;

/** An immutable position or direction. The platform independent type of the particle API. */
public final class Vec3 {
  public static final Vec3 ZERO = new Vec3(0, 0, 0);

  public final double x;
  public final double y;
  public final double z;

  public Vec3(double x, double y, double z) {
    this.x = x;
    this.y = y;
    this.z = z;
  }

  public static Vec3 of(double x, double y, double z) {
    return new Vec3(x, y, z);
  }

  public Vec3 add(double dx, double dy, double dz) {
    return new Vec3(x + dx, y + dy, z + dz);
  }

  public Vec3 add(Vec3 other) {
    return add(other.x, other.y, other.z);
  }

  public Vec3 subtract(Vec3 other) {
    return add(-other.x, -other.y, -other.z);
  }

  public Vec3 multiply(double factor) {
    return new Vec3(x * factor, y * factor, z * factor);
  }

  public double length() {
    return Math.sqrt(x * x + y * y + z * z);
  }

  /** The unit vector of the same direction, or {@link #ZERO} for the zero vector. */
  public Vec3 normalize() {
    double length = length();
    return length == 0 ? ZERO : multiply(1 / length);
  }

  @Override
  public boolean equals(Object o) {
    if (!(o instanceof Vec3)) {
      return false;
    }
    Vec3 v = (Vec3) o;
    return x == v.x && y == v.y && z == v.z;
  }

  @Override
  public int hashCode() {
    return Double.hashCode(x) * 961 + Double.hashCode(y) * 31 + Double.hashCode(z);
  }

  @Override
  public String toString() {
    return "Vec3(" + x + ", " + y + ", " + z + ")";
  }
}
