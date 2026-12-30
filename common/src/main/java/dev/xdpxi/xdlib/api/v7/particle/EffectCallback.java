package dev.xdpxi.xdlib.api.v7.particle;

/** Code that runs for an active effect, on the server thread. */
@FunctionalInterface
public interface EffectCallback {
  /**
   * @param effect the effect, which you can change while it runs
   * @param tick ticks since the effect became active, from 0
   */
  void tick(ParticleEffectAnimation effect, int tick);
}
