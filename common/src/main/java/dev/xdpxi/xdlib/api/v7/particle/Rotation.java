package dev.xdpxi.xdlib.api.v7.particle;

/** Vector rotations with the same conventions as the original library. */
final class Rotation {
  private Rotation() {}

  /** Rotates around X, then Y, then Z. Angles in radians. */
  static Vec3 xyz(Vec3 v, double ax, double ay, double az) {
    double x = v.x;
    double y = v.y;
    double z = v.z;
    if (ax != 0) {
      double cos = Math.cos(ax);
      double sin = Math.sin(ax);
      double ny = y * cos + z * sin;
      z = z * cos - y * sin;
      y = ny;
    }
    if (ay != 0) {
      double cos = Math.cos(ay);
      double sin = Math.sin(ay);
      double nx = x * cos + z * sin;
      z = z * cos - x * sin;
      x = nx;
    }
    if (az != 0) {
      double cos = Math.cos(az);
      double sin = Math.sin(az);
      double nx = x * cos + y * sin;
      y = y * cos - x * sin;
      x = nx;
    }
    return new Vec3(x, y, z);
  }

  /** Rotates by Minecraft yaw and pitch in degrees. The +X axis turns to the look direction. */
  static Vec3 yawPitch(Vec3 v, double yawDegrees, double pitchDegrees) {
    double yaw = Math.toRadians(-(yawDegrees + 90));
    double pitch = Math.toRadians(-pitchDegrees);
    double cosYaw = Math.cos(yaw);
    double sinYaw = Math.sin(yaw);
    double cosPitch = Math.cos(pitch);
    double sinPitch = Math.sin(pitch);
    double x = v.x * cosPitch - v.y * sinPitch;
    double y = v.x * sinPitch + v.y * cosPitch;
    double z = v.z * cosYaw - x * sinYaw;
    x = v.z * sinYaw + x * cosYaw;
    return new Vec3(x, y, z);
  }

  /**
   * Turns a flat image in the XY plane so that a viewer with this yaw and pitch sees it from the
   * front. The +X axis is the left side of the viewer.
   */
  static Vec3 facing(Vec3 v, double yawDegrees, double pitchDegrees) {
    return xyz(xyz(v, Math.toRadians(-pitchDegrees), 0, 0), 0, Math.toRadians(-yawDegrees), 0);
  }

  /** Unit vector of the look direction. */
  static Vec3 direction(double yawDegrees, double pitchDegrees) {
    double yaw = Math.toRadians(yawDegrees);
    double pitch = Math.toRadians(pitchDegrees);
    double flat = Math.cos(pitch);
    return new Vec3(-flat * Math.sin(yaw), -Math.sin(pitch), flat * Math.cos(yaw));
  }
}
