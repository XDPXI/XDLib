package dev.xdpxi.xdlib.particle;

import dev.xdpxi.xdlib.api.v7.particle.ParticleEffects;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** Runs particle effects on the Forge server tick. */
public final class ParticleHooks {
  private ParticleHooks() {}

  public static void init() {
    ParticleEffects.setSpawner(new PlatformParticles());
    MinecraftForge.EVENT_BUS.register(new ParticleHooks());
  }

  @SubscribeEvent
  public void onServerTick(TickEvent.ServerTickEvent event) {
    if (event.phase == TickEvent.Phase.END) {
      ParticleEffects.tick();
    }
  }
}
