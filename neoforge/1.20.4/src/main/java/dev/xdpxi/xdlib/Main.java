package dev.xdpxi.xdlib;

import static dev.xdpxi.xdlib.Common.log;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(Constants.MOD_ID)
public class Main {

  public Main(IEventBus modEventBus) {
    log.info("[XDLib] - Initializing...");

    Common.init();
    dev.xdpxi.xdlib.message.MessageNetwork.init(modEventBus);
    dev.xdpxi.xdlib.particle.ParticleHooks.init();

    log.info("[XDLib] - Testing window API (v7)...");
    dev.xdpxi.xdlib.api.v7.WindowProvider.init();

    log.info("[XDLib] - Testing register API (v7)...");
    dev.xdpxi.xdlib.api.v7.Register.init();

    log.info("[XDLib] - Initialized successfully!");
  }
}
