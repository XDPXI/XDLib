package dev.xdpxi.xdlib;

import static dev.xdpxi.xdlib.Common.log;

import net.fabricmc.api.ModInitializer;

public class Main implements ModInitializer {

  @Override
  public void onInitialize() {
    log.info("[XDLib] - Initializing...");

    dev.xdpxi.xdlib.dimension.FabricDimensionBackend dims =
        new dev.xdpxi.xdlib.dimension.FabricDimensionBackend();
    dims.hook();
    dev.xdpxi.xdlib.api.v7.dimension.Dimensions.setBackend(dims);

    Common.init();
    dev.xdpxi.xdlib.message.MessageNetwork.init();
    dev.xdpxi.xdlib.particle.ParticleHooks.init();

    log.info("[XDLib] - Testing register API (v7)...");
    dev.xdpxi.xdlib.api.v7.Register.init();

    log.info("[XDLib] - Initialized successfully!");
  }
}
