package dev.xdpxi.xdlib.particle;

import dev.xdpxi.xdlib.api.v7.particle.ParticleEffects;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.TickEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;

/** Runs particle effects on the NeoForge 20.4 server tick. */
public final class ParticleHooks {
  private ParticleHooks() {}

  public static void init() {
    ParticleEffects.setSpawner(new PlatformParticles());
    NeoForge.EVENT_BUS.addListener(
        (TickEvent.ServerTickEvent event) -> {
          if (event.phase == TickEvent.Phase.END) {
            ParticleEffects.tick();
          }
        });
    NeoForge.EVENT_BUS.addListener((ServerStoppingEvent event) -> ParticleEffects.stopAll());
  }
}
