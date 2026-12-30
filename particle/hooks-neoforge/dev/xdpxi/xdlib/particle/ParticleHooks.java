package dev.xdpxi.xdlib.particle;

import dev.xdpxi.xdlib.api.v7.particle.ParticleEffects;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Runs particle effects on the NeoForge server tick. */
public final class ParticleHooks {
  private ParticleHooks() {}

  public static void init() {
    ParticleEffects.setSpawner(new PlatformParticles());
    NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> ParticleEffects.tick());
    NeoForge.EVENT_BUS.addListener((ServerStoppingEvent event) -> ParticleEffects.stopAll());
  }
}
