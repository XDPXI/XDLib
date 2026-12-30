package dev.xdpxi.xdlib.particle;

import dev.xdpxi.xdlib.api.v7.particle.ParticleEffects;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

/** Runs particle effects on the Fabric server tick. */
public final class ParticleHooks {
  private ParticleHooks() {}

  public static void init() {
    ParticleEffects.setSpawner(new PlatformParticles());
    ServerTickEvents.END_SERVER_TICK.register(server -> ParticleEffects.tick());
    ServerLifecycleEvents.SERVER_STOPPING.register(server -> ParticleEffects.stopAll());
  }
}
