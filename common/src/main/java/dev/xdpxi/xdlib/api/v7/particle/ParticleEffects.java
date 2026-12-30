package dev.xdpxi.xdlib.api.v7.particle;

import dev.xdpxi.xdlib.api.v7.particle.spi.ParticleSpawner;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/** The engine that runs all active effects, and the global limits. */
public final class ParticleEffects {
  private static final int MAX_CACHED_DUST = 4096;

  private static final class Run {
    final ParticleEffectAnimation effect;
    final int generation;
    boolean started;

    Run(ParticleEffectAnimation effect, int generation) {
      this.effect = effect;
      this.generation = generation;
    }
  }

  private static final Queue<Run> PENDING = new ConcurrentLinkedQueue<>();
  private static final List<Run> ACTIVE = new ArrayList<>();
  private static final Map<Dust, Object> DUSTS =
      new LinkedHashMap<Dust, Object>(64, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Dust, Object> eldest) {
          return size() > MAX_CACHED_DUST;
        }
      };

  private static volatile ParticleSpawner spawner;
  private static volatile int globalLimit = 20000;
  private static volatile int maxEffects = 1000;
  private static int globalRemaining = Integer.MAX_VALUE;
  private static volatile int activeCount;

  private ParticleEffects() {}

  /** Called by the loader entry point. Not for mods. */
  public static void setSpawner(ParticleSpawner newSpawner) {
    spawner = newSpawner;
    synchronized (DUSTS) {
      DUSTS.clear();
    }
  }

  static ParticleSpawner spawner() {
    ParticleSpawner s = spawner;
    if (s == null) {
      throw new IllegalStateException(
          "No particle backend. XDLib particle effects need a server with worlds"
              + " (Fabric, NeoForge, Forge or Bukkit).");
    }
    return s;
  }

  /**
   * Converts a native vector, block position or Bukkit location to a {@link Vec3}. A {@link Vec3}
   * returns as it is.
   */
  public static Vec3 position(Object position) {
    return position instanceof Vec3 ? (Vec3) position : spawner().position(position);
  }

  /** Most particles that all effects together spawn in one tick. Default 20000. */
  public static int globalParticleLimit() {
    return globalLimit;
  }

  public static void globalParticleLimit(int limit) {
    globalLimit = Math.max(0, limit);
  }

  /** Most effects that can be active at one time. Default 1000. */
  public static int maxActiveEffects() {
    return maxEffects;
  }

  public static void maxActiveEffects(int max) {
    maxEffects = Math.max(0, max);
  }

  /** Effects that run or wait for their first tick. */
  public static int activeEffects() {
    return activeCount + PENDING.size();
  }

  static void schedule(ParticleEffectAnimation effect, int generation) {
    if (activeEffects() >= maxEffects) {
      throw new IllegalStateException(
          "Too many active particle effects (limit " + maxEffects + ")");
    }
    PENDING.add(new Run(effect, generation));
  }

  /** Called once each server tick by the loader. Not for mods. */
  public static void tick() {
    globalRemaining = globalLimit;
    Run next;
    while ((next = PENDING.poll()) != null) {
      ACTIVE.add(next);
    }
    activeCount = ACTIVE.size();
    for (Iterator<Run> it = ACTIVE.iterator(); it.hasNext(); ) {
      Run run = it.next();
      ParticleEffectAnimation effect = run.effect;
      // A newer run() of the same effect replaces this one.
      if (effect.generation() != run.generation) {
        it.remove();
        continue;
      }
      boolean done;
      boolean completed = false;
      try {
        if (!run.started) {
          run.started = true;
          effect.begin();
        }
        if (effect.stopRequested()) {
          done = true;
        } else {
          done = effect.advance();
          completed = done && !effect.stopRequested();
        }
      } catch (RuntimeException | LinkageError e) {
        System.err.println("[XDLib] Stopped a particle effect that failed: " + e);
        done = true;
      }
      if (done) {
        it.remove();
        effect.end(run.generation, completed);
      }
    }
    activeCount = ACTIVE.size();
  }

  /** Stops every effect at once. XDLib calls it when the server stops. */
  public static void stopAll() {
    for (Run run : ACTIVE) {
      run.effect.end(run.generation, false);
    }
    ACTIVE.clear();
    Run next;
    while ((next = PENDING.poll()) != null) {
      next.effect.end(next.generation, false);
    }
    activeCount = 0;
  }

  static boolean takeGlobal() {
    if (globalRemaining <= 0) {
      return false;
    }
    globalRemaining--;
    return true;
  }

  static Object dust(Dust dust) {
    synchronized (DUSTS) {
      Object cached = DUSTS.get(dust);
      if (cached == null) {
        cached = spawner().dust(dust.rgb(), dust.size());
        DUSTS.put(dust, cached);
      }
      return cached;
    }
  }

  static Object resolve(ParticleEffectAnimation effect, Object particle) {
    return particle instanceof Dust
        ? dust((Dust) particle)
        : spawner().particle(effect.world(), particle);
  }
}
