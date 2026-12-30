package dev.xdpxi.xdlib;

import static dev.xdpxi.xdlib.Common.log;

import dev.xdpxi.xdlib.api.v7.Register;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLLoadCompleteEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.event.FMLServerStoppedEvent;
import net.minecraftforge.fml.relauncher.Side;

@Mod(
    modid = Constants.MOD_ID,
    name = "XD's Library",
    version = Constants.VERSION + "-forge-1.12.2",
    acceptedMinecraftVersions = "[1.12.2]")
public class Main {
  private static final dev.xdpxi.xdlib.dimension.ForgeDimensionBackend DIMENSIONS =
      new dev.xdpxi.xdlib.dimension.ForgeDimensionBackend();

  @Mod.EventHandler
  public void preInit(FMLPreInitializationEvent event) {
    log.info("[XDLib] - Initializing...");

    dev.xdpxi.xdlib.api.v7.dimension.Dimensions.setBackend(DIMENSIONS);

    Common.init();
    dev.xdpxi.xdlib.message.MessageNetwork.init();
    dev.xdpxi.xdlib.particle.ParticleHooks.init();

    log.info("[XDLib] - Testing register API (v7)...");
    Register.init();

    if (event.getSide() == Side.CLIENT) {
      // A separate class keeps client only classes away from a dedicated server.
      ClientInit.init();
    }

    log.info("[XDLib] - Initialized successfully!");
  }

  @Mod.EventHandler
  public void serverStarting(FMLServerStartingEvent event) {
    DIMENSIONS.onServerStarting(event.getServer());
  }

  @Mod.EventHandler
  public void serverStopped(FMLServerStoppedEvent event) {
    DIMENSIONS.onServerStopped();
  }

  @Mod.EventHandler
  public void loadComplete(FMLLoadCompleteEvent event) {
    if (event.getSide() == Side.CLIENT) {
      ClientInit.loadComplete();
    }
  }

  @Mod.EventHandler
  public void serverStopping(net.minecraftforge.fml.common.event.FMLServerStoppingEvent event) {
    dev.xdpxi.xdlib.api.v7.particle.ParticleEffects.stopAll();
  }
}
