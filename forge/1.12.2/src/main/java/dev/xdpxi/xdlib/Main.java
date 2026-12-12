package dev.xdpxi.xdlib;

import static dev.xdpxi.xdlib.Common.log;

import dev.xdpxi.xdlib.api.v7.Register;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLLoadCompleteEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.relauncher.Side;

@Mod(
    modid = Constants.MOD_ID,
    name = "XD's Library",
    version = Constants.VERSION + "-forge-1.12.2",
    acceptedMinecraftVersions = "[1.12.2]")
public class Main {

  @Mod.EventHandler
  public void preInit(FMLPreInitializationEvent event) {
    log.info("[XDLib] - Initializing...");

    Common.init();

    log.info("[XDLib] - Testing register API (v7)...");
    Register.init();

    if (event.getSide() == Side.CLIENT) {
      // A separate class keeps client only classes away from a dedicated server.
      ClientInit.init();
    }

    log.info("[XDLib] - Initialized successfully!");
  }

  @Mod.EventHandler
  public void loadComplete(FMLLoadCompleteEvent event) {
    if (event.getSide() == Side.CLIENT) {
      ClientInit.loadComplete();
    }
  }
}
