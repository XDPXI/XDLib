package dev.xdpxi.xdlib.particle;

import dev.xdpxi.xdlib.api.v7.particle.ParticleEffects;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.event.server.FMLServerStoppingEvent;

/** Runs particle effects on the Forge server tick. */
public final class ParticleHooks {
  private ParticleHooks() {}

  public static void init() {
    ParticleEffects.setSpawner(new PlatformParticles());
    MinecraftForge.EVENT_BUS.addListener(
        (TickEvent.ServerTickEvent event) -> {
          if (event.phase == TickEvent.Phase.END) {
            ParticleEffects.tick();
          }
        });
    MinecraftForge.EVENT_BUS.addListener(
        (FMLServerStoppingEvent event) -> ParticleEffects.stopAll());
  }
}
