package dev.xdpxi.xdlib.api.v7.particle;

import java.util.Objects;

/**
 * A particle effect that the server spawns, so clients need no mod to see it.
 *
 * <pre>{@code
 * ParticleEffectAnimation effect =
 *     ParticleEffectAnimation.sphere(world, "minecraft:flame", Vec3.of(0, 80, 0))
 *         .radius(5)
 *         .particles(100)
 *         .duration(200)
 *         .build();
 * effect.run();
 * }</pre>
 *
 * <p>{@code world} is the native server world: {@code ServerLevel}, {@code ServerWorld}, {@code
 * WorldServer} or a Bukkit {@code World}. {@code particle} is a native particle object, a particle
 * id string, or a {@link Dust}. A position is a {@link Vec3}, or a native vector, block position or
 * Bukkit {@code Location}.
 *
 * <p>Effects run on the server tick, one frame each tick. You can change any setting while an
 * effect runs, from an {@link EffectCallback} or from other server thread code. Call {@link #run()}
 * from any thread.
 */
public abstract class ParticleEffectAnimation implements Cloneable {
  /** Longest run of one effect: one hour of ticks. */
  public static final int MAX_DURATION = 72000;

  // Configuration. Package private so that FluentEffect can set it.
  Object world;
  Object particle;
  Vec3 origin;
  Vec3 originOffset = Vec3.ZERO;
  Object originEntity;
  boolean eyePosition;
  boolean updatePosition = true;
  boolean followRotation = true;
  float yaw;
  float pitch;
  float yawOffset;
  float pitchOffset;
  double rotationX;
  double rotationY;
  double rotationZ;
  double spinX;
  double spinY;
  double spinZ;
  double animationSpeed = 1;
  int duration = 20;
  int delay;
  int interval = 1;
  int particleLimit = 5000;
  int limitWindow = 1;
  boolean forced;
  Integer color;
  float particleSize = 1f;
  EffectCallback finishCallback;

  // State of the current run.
  private volatile int generation;
  private volatile boolean running;
  private volatile boolean stopRequested;
  private volatile boolean finished;
  private EffectCallback tickCallback;
  private int tick;
  private int waited;
  private int frame;
  private int windowUsed;
  private long truncatedFrames;
  private boolean truncated;
  private boolean warned;
  private Object resolvedParticle;
  private Object resolvedFrom;
  private ParticleEffectAnimation host;

  ParticleEffectAnimation(Object world, Object particle, Object origin) {
    this.world = Objects.requireNonNull(world, "world");
    this.particle = particle;
    this.origin = ParticleEffects.position(Objects.requireNonNull(origin, "origin"));
  }

  // ---------------------------------------------------------------- factories

  public static SphereEffect sphere(Object world, Object particle, Object origin) {
    return new SphereEffect(world, particle, origin);
  }

  public static AnimatedSphereEffect animatedSphere(Object world, Object particle, Object origin) {
    return new AnimatedSphereEffect(world, particle, origin);
  }

  public static CuboidEffect cuboid(Object world, Object particle, Object origin) {
    return new CuboidEffect(world, particle, origin);
  }

  public static VortexEffect vortex(Object world, Object particle, Object origin) {
    return new VortexEffect(world, particle, origin);
  }

  public static ConeEffect cone(Object world, Object particle, Object origin) {
    return new ConeEffect(world, particle, origin);
  }

  public static DonutEffect donut(Object world, Object particle, Object origin) {
    return new DonutEffect(world, particle, origin);
  }

  public static ArcEffect arc(Object world, Object particle, Object origin) {
    return new ArcEffect(world, particle, origin);
  }

  public static LineEffect line(Object world, Object particle, Object origin) {
    return new LineEffect(world, particle, origin);
  }

  public static AnimatedCircleEffect circle(Object world, Object particle, Object origin) {
    return new AnimatedCircleEffect(world, particle, origin);
  }

  /** An image in coloured dust, so it needs no particle. */
  public static ImageEffect image(Object world, Object origin, ParticleImage image) {
    return new ImageEffect(world, origin, image);
  }

  /** An image from a file path or an http(s) URL. See {@link ParticleImage#from(String)}. */
  public static ImageEffect image(Object world, Object origin, String fileOrUrl) {
    return new ImageEffect(world, origin, ParticleImage.from(fileOrUrl));
  }

  public static TextEffect text(Object world, Object particle, Object origin, String text) {
    return new TextEffect(world, particle, origin, text);
  }

  // ---------------------------------------------------------------- execution

  /**
   * Starts the effect on the next server tick. A running effect starts again from the beginning.
   */
  public void run() {
    start(null);
  }

  /** Starts the effect and runs {@code onTick} each tick while it is active. */
  public void run(Runnable onTick) {
    Objects.requireNonNull(onTick, "onTick");
    start((effect, tick) -> onTick.run());
  }

  /** Starts the effect and runs {@code onTick} each tick, with the effect and the tick number. */
  public void run(EffectCallback onTick) {
    start(Objects.requireNonNull(onTick, "onTick"));
  }

  /** Runs for this many seconds (20 ticks each). The minimum is one tick. */
  public void runFor(double seconds) {
    setSeconds(seconds);
    start(null);
  }

  public void runFor(double seconds, Runnable onTick) {
    setSeconds(seconds);
    run(onTick);
  }

  public void runFor(double seconds, EffectCallback onTick) {
    setSeconds(seconds);
    run(onTick);
  }

  private void setSeconds(double seconds) {
    if (!(seconds >= 0)) {
      throw new IllegalArgumentException("seconds must not be negative: " + seconds);
    }
    setIterations((int) Math.min(MAX_DURATION, Math.max(1, Math.round(seconds * 20))));
  }

  private synchronized void start(EffectCallback onTick) {
    validate();
    ParticleEffects.spawner().checkWorld(world);
    if (particle != null || color != null) {
      nativeParticle();
    }
    int next = generation + 1;
    boolean wasRunning = running;
    // schedule() throws before the old run changes.
    ParticleEffects.schedule(this, next);
    generation = next;
    tickCallback = onTick;
    stopRequested = false;
    finished = false;
    running = true;
    if (!wasRunning) {
      truncatedFrames = 0;
      warned = false;
    }
  }

  /** Stops the effect. No more particles spawn after the current one. */
  public void stop() {
    stopRequested = true;
  }

  /** True from {@link #run()} until the effect completes or stops. */
  public boolean isRunning() {
    return running && !stopRequested;
  }

  /** True when the last run ended, because it completed or because it was stopped. */
  public boolean isFinished() {
    return finished;
  }

  /** Ticks of the current run. */
  public int ticksElapsed() {
    return tick;
  }

  /** Frames that a particle limit cut short in the current or last run. */
  public long truncatedFrames() {
    return truncatedFrames;
  }

  /** An independent effect with the same settings, not running. */
  public ParticleEffectAnimation copy() {
    try {
      ParticleEffectAnimation copy = (ParticleEffectAnimation) super.clone();
      copy.generation = 0;
      copy.running = false;
      copy.stopRequested = false;
      copy.finished = false;
      copy.tickCallback = null;
      copy.reset();
      copy.copied();
      return copy;
    } catch (CloneNotSupportedException e) {
      throw new AssertionError(e);
    }
  }

  // ---------------------------------------------------------------- engine

  int generation() {
    return generation;
  }

  boolean stopRequested() {
    return stopRequested;
  }

  private void reset() {
    tick = 0;
    waited = 0;
    frame = 0;
    windowUsed = 0;
    truncated = false;
  }

  void begin() {
    reset();
  }

  /** One server tick. Returns true when the effect is complete. */
  boolean advance() {
    if (waited < delay) {
      waited++;
      return false;
    }
    if (!ready()) {
      // Give up when the content never becomes ready.
      return ++waited > delay + MAX_DURATION;
    }
    if (!followEntity()) {
      stopRequested = true;
      return true;
    }
    EffectCallback callback = tickCallback;
    if (callback != null) {
      callback.tick(this, tick);
      if (stopRequested) {
        return true;
      }
    }
    if (tick % limitWindow == 0) {
      windowUsed = 0;
    }
    if (tick % interval == 0) {
      truncated = false;
      renderFrame(currentOrigin(), frame++);
      if (truncated) {
        truncatedFrames++;
        if (!warned) {
          warned = true;
          System.err.println(
              "[XDLib] A particle limit cut a "
                  + getClass().getSimpleName()
                  + " short. Raise particleLimit or ParticleEffects.globalParticleLimit.");
        }
      }
    }
    tick++;
    return tick >= duration;
  }

  void end(int run, boolean completed) {
    synchronized (this) {
      if (run != generation) {
        return;
      }
      running = false;
      finished = true;
    }
    if (completed && finishCallback != null) {
      try {
        finishCallback.tick(this, tick);
      } catch (RuntimeException e) {
        System.err.println("[XDLib] A particle onFinish callback failed: " + e);
      }
    }
  }

  private boolean followEntity() {
    Object entity = originEntity;
    if (entity == null) {
      return true;
    }
    if (ParticleEffects.spawner().isRemoved(entity)) {
      return false;
    }
    if (updatePosition) {
      origin = ParticleEffects.spawner().entityPosition(entity, eyePosition);
    }
    if (followRotation) {
      float[] rotation = ParticleEffects.spawner().entityRotation(entity);
      yaw = rotation[0];
      pitch = rotation[1];
    }
    return true;
  }

  Vec3 currentOrigin() {
    return origin.add(originOffset);
  }

  /** Draws one frame with the shared rotation. Also used for effects inside other effects. */
  void renderFrame(Vec3 at, int number) {
    double time = number * animationSpeed;
    render(
        new Emitter(
            this,
            at,
            Math.toRadians(rotationX + spinX * time),
            Math.toRadians(rotationY + spinY * time),
            Math.toRadians(rotationZ + spinZ * time)),
        number);
  }

  /** Draws this effect as a part of another effect, with the limits of that effect. */
  void drawInside(ParticleEffectAnimation outer, Vec3 at, int number) {
    Object ownWorld = world;
    ParticleEffectAnimation ownHost = host;
    world = outer.world;
    host = outer;
    try {
      renderFrame(at.add(originOffset), number);
    } finally {
      world = ownWorld;
      host = ownHost;
    }
  }

  /** Counts one particle against the limits. */
  boolean take() {
    if (host != null) {
      return host.take();
    }
    if (stopRequested || windowUsed >= particleLimit || !ParticleEffects.takeGlobal()) {
      truncated |= !stopRequested;
      return false;
    }
    windowUsed++;
    return true;
  }

  Object nativeParticle() {
    Object source = color != null ? (Object) Dust.of(color, particleSize) : particle;
    if (source == null) {
      throw new IllegalStateException("No particle: set particle(...) or color(...)");
    }
    if (resolvedParticle == null || !source.equals(resolvedFrom)) {
      resolvedParticle = ParticleEffects.resolve(this, source);
      resolvedFrom = source;
    }
    return resolvedParticle;
  }

  /** Draws frame {@code number}, with points relative to the origin. */
  abstract void render(Emitter out, int number);

  /** False while the effect waits for content, for example an image that loads. */
  boolean ready() {
    return true;
  }

  /** Lets a copy drop mutable state that it shares with the original. */
  void copied() {}

  /** Throws when a required setting is missing. */
  void validate() {
    if (particle == null && color == null) {
      throw new IllegalStateException("No particle: set particle(...) or color(...)");
    }
  }

  // ---------------------------------------------------------------- getters

  public Object world() {
    return world;
  }

  public Object particle() {
    return particle;
  }

  public Vec3 origin() {
    return origin;
  }

  public Vec3 offset() {
    return originOffset;
  }

  public Object followedEntity() {
    return originEntity;
  }

  public boolean eyePosition() {
    return eyePosition;
  }

  public boolean updatePosition() {
    return updatePosition;
  }

  public boolean followRotation() {
    return followRotation;
  }

  /** Effective yaw in degrees, with the offset. */
  public float yaw() {
    return yaw + yawOffset;
  }

  /** Effective pitch in degrees, with the offset. */
  public float pitch() {
    return pitch + pitchOffset;
  }

  public float yawOffset() {
    return yawOffset;
  }

  public float pitchOffset() {
    return pitchOffset;
  }

  public Vec3 rotation() {
    return new Vec3(rotationX, rotationY, rotationZ);
  }

  public Vec3 spin() {
    return new Vec3(spinX, spinY, spinZ);
  }

  public double animationSpeed() {
    return animationSpeed;
  }

  public int duration() {
    return duration;
  }

  public int getIterations() {
    return duration;
  }

  /** Number of ticks that the effect runs, from 1 to {@link #MAX_DURATION}. */
  public void setIterations(int iterations) {
    if (iterations < 1) {
      throw new IllegalArgumentException("iterations must be at least 1: " + iterations);
    }
    duration = Math.min(iterations, MAX_DURATION);
  }

  public int delay() {
    return delay;
  }

  public int interval() {
    return interval;
  }

  public int particleLimit() {
    return particleLimit;
  }

  public int limitWindow() {
    return limitWindow;
  }

  public boolean forced() {
    return forced;
  }

  /** Dust colour that replaces the particle, or null. */
  public Integer color() {
    return color;
  }

  public float particleSize() {
    return particleSize;
  }
}
