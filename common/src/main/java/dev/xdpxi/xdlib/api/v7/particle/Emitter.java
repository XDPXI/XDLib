package dev.xdpxi.xdlib.api.v7.particle;

/** Receives the points of one frame, relative to the origin, and applies the particle limits. */
final class Emitter {
  private final ParticleEffectAnimation effect;
  private final Vec3 origin;
  private final double ax;
  private final double ay;
  private final double az;

  Emitter(ParticleEffectAnimation effect, Vec3 origin, double ax, double ay, double az) {
    this.effect = effect;
    this.origin = origin;
    this.ax = ax;
    this.ay = ay;
    this.az = az;
  }

  /** Spawns one particle of the effect. Returns false when a limit stops this frame. */
  boolean emit(double x, double y, double z) {
    return send(new Vec3(x, y, z), null);
  }

  boolean emit(Vec3 offset) {
    return send(offset, null);
  }

  /** Spawns a different particle, for example a secondary particle or an image pixel. */
  boolean emit(Vec3 offset, Object particle) {
    return send(offset, particle);
  }

  private boolean send(Vec3 offset, Object other) {
    if (!effect.take()) {
      return false;
    }
    Object particle =
        other == null ? effect.nativeParticle() : ParticleEffects.resolve(effect, other);
    Vec3 p = Rotation.xyz(offset, ax, ay, az);
    ParticleEffects.spawner()
        .spawn(
            effect.world(),
            particle,
            origin.x + p.x,
            origin.y + p.y,
            origin.z + p.z,
            effect.forced());
    return true;
  }
}
