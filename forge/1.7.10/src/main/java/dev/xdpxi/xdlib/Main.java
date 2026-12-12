package dev.xdpxi.xdlib;

import static dev.xdpxi.xdlib.Common.log;

import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.event.FMLLoadCompleteEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.relauncher.Side;
import dev.xdpxi.xdlib.api.v7.Register;

@Mod(
    modid = Constants.MOD_ID,
    name = "XD's Library",
    version = Constants.VERSION + "-forge-1.7.10",
    acceptedMinecraftVersions = "[1.7.10]")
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
