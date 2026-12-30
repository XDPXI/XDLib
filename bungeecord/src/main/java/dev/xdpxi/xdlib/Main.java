package dev.xdpxi.xdlib;

import static dev.xdpxi.xdlib.Common.log;

import dev.xdpxi.xdlib.api.v7.message.MessageTransport;
import dev.xdpxi.xdlib.api.v7.message.Messages;
import net.md_5.bungee.api.ProxyServer;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.plugin.Plugin;

public class Main extends Plugin {
  @Override
  public void onEnable() {
    log.info("[XDLib] - Enabling...");

    Common.init();
    getProxy().registerChannel(MessageTransport.CHANNEL);
    Messages.setTransport(
        new MessageTransport() {
          @Override
          public void send(Object player, byte[] data) {
            ((ProxiedPlayer) player).sendData(CHANNEL, data);
          }

          @Override
          public Iterable<?> players(Object server) {
            return ((ProxyServer) server).getPlayers();
          }
        });

    log.info("[XDLib] - Enabled!");
  }

  @Override
  public void onDisable() {
    log.info("[XDLib] - Disabling...");

    log.info("[XDLib] - Disabled!");
  }
}
