package dev.xdpxi.xdlib.particle;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import dev.xdpxi.xdlib.api.v7.particle.ParticleEffects;

/** Runs particle effects on the Forge server tick. */
public final class ParticleHooks {
  private ParticleHooks() {}

  public static void init() {
    ParticleEffects.setSpawner(new PlatformParticles());
    FMLCommonHandler.instance().bus().register(new ParticleHooks());
  }

  @SubscribeEvent
  public void onServerTick(TickEvent.ServerTickEvent event) {
    if (event.phase == TickEvent.Phase.END) {
      ParticleEffects.tick();
    }
  }
}
