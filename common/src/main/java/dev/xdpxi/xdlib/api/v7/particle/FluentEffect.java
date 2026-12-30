package dev.xdpxi.xdlib.api.v7.particle;

import java.util.Objects;

/** The shared settings of all effects. Every setter returns the effect, so calls chain. */
@SuppressWarnings("unchecked")
public abstract class FluentEffect<E extends FluentEffect<E>> extends ParticleEffectAnimation {
  FluentEffect(Object world, Object particle, Object origin) {
    super(world, particle, origin);
  }

  final E self() {
    return (E) this;
  }

  /**
   * Checks the required settings and returns an independent copy of this effect. The builder stays
   * usable as a template.
   */
  public E build() {
    validate();
    return (E) copy();
  }

  @Override
  public E copy() {
    return (E) super.copy();
  }

  public E world(Object world) {
    this.world = Objects.requireNonNull(world, "world");
    return self();
  }

  public E particle(Object particle) {
    this.particle = particle;
    return self();
  }

  public E origin(Object origin) {
    this.origin = ParticleEffects.position(Objects.requireNonNull(origin, "origin"));
    return self();
  }

  /** Moves every point by this much. */
  public E offset(Vec3 offset) {
    this.originOffset = offset == null ? Vec3.ZERO : offset;
    return self();
  }

  public E offset(double x, double y, double z) {
    return offset(new Vec3(x, y, z));
  }

  /** Takes the origin, yaw and pitch from a native entity. The effect stops when it is removed. */
  public E follow(Object entity) {
    this.originEntity = entity;
    if (entity != null) {
      // Take the position now, so that an effect with updatePosition(false) has it.
      this.origin = ParticleEffects.spawner().entityPosition(entity, eyePosition);
      float[] rotation = ParticleEffects.spawner().entityRotation(entity);
      if (followRotation) {
        this.yaw = rotation[0];
        this.pitch = rotation[1];
      }
    }
    return self();
  }

  /** Uses the eye position of the followed entity instead of its feet. */
  public E eyePosition(boolean eyePosition) {
    this.eyePosition = eyePosition;
    if (originEntity != null) {
      this.origin = ParticleEffects.spawner().entityPosition(originEntity, eyePosition);
    }
    return self();
  }

  /** False keeps the position that the followed entity had at {@link #follow}. Default true. */
  public E updatePosition(boolean update) {
    this.updatePosition = update;
    return self();
  }

  /** False keeps yaw and pitch while the effect follows an entity. Default true. */
  public E followRotation(boolean follow) {
    this.followRotation = follow;
    return self();
  }

  public E yaw(float yaw) {
    this.yaw = yaw;
    return self();
  }

  public E pitch(float pitch) {
    this.pitch = pitch;
    return self();
  }

  /** Minecraft angles in degrees. Yaw 0 is south. Pitch -90 is up. */
  public E facing(float yaw, float pitch) {
    this.yaw = yaw;
    this.pitch = pitch;
    return self();
  }

  /** Sets yaw and pitch from a direction vector. */
  public E direction(Vec3 direction) {
    Vec3 d = direction.normalize();
    if (!d.equals(Vec3.ZERO)) {
      yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
      pitch = (float) Math.toDegrees(-Math.asin(d.y));
    }
    return self();
  }

  public E yawOffset(float degrees) {
    this.yawOffset = degrees;
    return self();
  }

  public E pitchOffset(float degrees) {
    this.pitchOffset = degrees;
    return self();
  }

  /** Turns the whole shape around the vertical axis, in degrees. */
  public E rotation(double degrees) {
    return rotation(0, degrees, 0);
  }

  /** Turns the whole shape around the origin: X, then Y, then Z, in degrees. */
  public E rotation(double x, double y, double z) {
    this.rotationX = x;
    this.rotationY = y;
    this.rotationZ = z;
    return self();
  }

  /** Rotation that the effect adds each frame, in degrees. */
  public E spin(double x, double y, double z) {
    this.spinX = x;
    this.spinY = y;
    this.spinZ = z;
    return self();
  }

  /** Multiplies spin and growth. Default 1. */
  public E animationSpeed(double speed) {
    this.animationSpeed = speed;
    return self();
  }

  /** Run time in ticks. 20 ticks are one second. Default 20. */
  public E duration(int ticks) {
    setIterations(ticks);
    return self();
  }

  /** Same as {@link #duration(int)}. */
  public E iterations(int iterations) {
    return duration(iterations);
  }

  /** Runs for {@link ParticleEffectAnimation#MAX_DURATION} ticks or until {@link #stop()}. */
  public E forever() {
    return duration(MAX_DURATION);
  }

  /** Ticks to wait before the first frame. */
  public E delay(int ticks) {
    this.delay = Math.max(0, ticks);
    return self();
  }

  /** Draws one frame every {@code ticks} ticks. Default 1. */
  public E interval(int ticks) {
    this.interval = atLeast(ticks, 1, "interval");
    return self();
  }

  /** Most particles of this effect in one limit window. Default 5000. */
  public E particleLimit(int limit) {
    this.particleLimit = atLeast(limit, 0, "particleLimit");
    return self();
  }

  /** Ticks that share one particle limit. Default 1: the limit is per tick. */
  public E limitWindow(int ticks) {
    this.limitWindow = atLeast(ticks, 1, "limitWindow");
    return self();
  }

  /** Forced particles are visible from far away and ignore the client particle setting. */
  public E forced(boolean forced) {
    this.forced = forced;
    return self();
  }

  /** Draws the effect with dust of this colour ({@code 0xRRGGBB}). */
  public E color(int rgb) {
    this.color = rgb & 0xFFFFFF;
    return self();
  }

  /** Scale of dust particles from {@link #color} and images. */
  public E particleSize(float size) {
    this.particleSize = size;
    return self();
  }

  /** Runs when the effect completes its duration, not when it is stopped. */
  public E onFinish(EffectCallback callback) {
    this.finishCallback = callback;
    return self();
  }

  static int atLeast(int value, int minimum, String name) {
    if (value < minimum) {
      throw new IllegalArgumentException(name + " must be at least " + minimum + ": " + value);
    }
    return value;
  }
}
