package dev.xdpxi.xdlib;

import static dev.xdpxi.xdlib.Common.log;

import dev.xdpxi.xdlib.api.v7.Register;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(Constants.MOD_ID)
public class Main {

  public Main() {
    log.info("[XDLib] - Initializing...");

    dev.xdpxi.xdlib.dimension.ForgeDimensionBackend dims =
        new dev.xdpxi.xdlib.dimension.ForgeDimensionBackend();
    dims.hook();
    dev.xdpxi.xdlib.api.v7.dimension.Dimensions.setBackend(dims);

    Common.init();
    dev.xdpxi.xdlib.message.MessageNetwork.init();
    dev.xdpxi.xdlib.particle.ParticleHooks.init();

    log.info("[XDLib] - Testing window API (v7)...");
    dev.xdpxi.xdlib.api.v7.WindowProvider.init();

    log.info("[XDLib] - Testing register API (v7)...");
    IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
    Register.init(modBus);

    log.info("[XDLib] - Initialized successfully!");
  }
}
