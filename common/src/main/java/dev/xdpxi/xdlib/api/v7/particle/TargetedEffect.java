package dev.xdpxi.xdlib.api.v7.particle;

/** An effect with a second point: the end of a line or arc, or the opposite cuboid corner. */
public abstract class TargetedEffect<E extends TargetedEffect<E>> extends FluentEffect<E> {
  private Vec3 target;
  private Vec3 targetOffset = Vec3.ZERO;
  private Object targetEntity;
  private boolean targetEyePosition;
  private boolean updateTarget = true;

  TargetedEffect(Object world, Object particle, Object origin) {
    super(world, particle, origin);
  }

  public E target(Object target) {
    this.target = target == null ? null : ParticleEffects.position(target);
    return self();
  }

  public E targetOffset(Vec3 offset) {
    this.targetOffset = offset == null ? Vec3.ZERO : offset;
    return self();
  }

  /** Takes the target from a native entity. */
  public E followTarget(Object entity) {
    this.targetEntity = entity;
    if (entity != null) {
      this.target = ParticleEffects.spawner().entityPosition(entity, targetEyePosition);
    }
    return self();
  }

  public E targetEyePosition(boolean eyePosition) {
    this.targetEyePosition = eyePosition;
    return followTarget(targetEntity);
  }

  public E updateTarget(boolean update) {
    this.updateTarget = update;
    return self();
  }

  /** The target with its offset, or null. */
  public Vec3 target() {
    return target == null ? null : target.add(targetOffset);
  }

  public Vec3 targetOffset() {
    return targetOffset;
  }

  public Object followedTarget() {
    return targetEntity;
  }

  public boolean targetEyePosition() {
    return targetEyePosition;
  }

  public boolean updateTarget() {
    return updateTarget;
  }

  @Override
  void renderFrame(Vec3 at, int number) {
    // A removed target keeps its last position.
    if (targetEntity != null
        && updateTarget
        && !ParticleEffects.spawner().isRemoved(targetEntity)) {
      target = ParticleEffects.spawner().entityPosition(targetEntity, targetEyePosition);
    }
    super.renderFrame(at, number);
  }
}
