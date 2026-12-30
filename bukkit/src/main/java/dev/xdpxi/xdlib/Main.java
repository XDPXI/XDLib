package dev.xdpxi.xdlib;

import static dev.xdpxi.xdlib.Common.log;

import dev.xdpxi.xdlib.api.v7.dimension.Dimensions;
import dev.xdpxi.xdlib.api.v7.message.MessageTransport;
import dev.xdpxi.xdlib.api.v7.message.Messages;
import dev.xdpxi.xdlib.api.v7.particle.ParticleEffects;
import dev.xdpxi.xdlib.dimension.BukkitDimensionBackend;
import dev.xdpxi.xdlib.particle.PlatformParticles;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public class Main extends JavaPlugin {
  private BukkitDimensionBackend dimensions;

  @Override
  public void onEnable() {
    log.info("[XDLib] - Enabling...");

    // The backend must be set before Common.init() loads dimension files.
    dimensions = new BukkitDimensionBackend(this);
    Dimensions.setBackend(dimensions);

    Common.init();
    installMessages();
    installParticles();

    log.info("[XDLib] - Enabled!");
  }

  private void installParticles() {
    ParticleEffects.setSpawner(new PlatformParticles());
    getServer().getScheduler().runTaskTimer(this, ParticleEffects::tick, 1, 1);
  }

  private void installMessages() {
    getServer().getMessenger().registerOutgoingPluginChannel(this, MessageTransport.CHANNEL);
    Messages.setTransport(
        new MessageTransport() {
          @Override
          public void send(Object player, byte[] data) {
            ((Player) player).sendPluginMessage(Main.this, CHANNEL, data);
          }

          @Override
          public Iterable<?> players(Object server) {
            return ((Server) server).getOnlinePlayers();
          }
        });
  }

  @Override
  public void onDisable() {
    log.info("[XDLib] - Disabling...");

    ParticleEffects.stopAll();
    if (dimensions != null) dimensions.shutdown();

    log.info("[XDLib] - Disabled!");
  }
}
