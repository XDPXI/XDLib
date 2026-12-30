package dev.xdpxi.xdlib;

import static dev.xdpxi.xdlib.Common.log;

import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.plugin.Plugin;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.messages.MinecraftChannelIdentifier;
import dev.xdpxi.xdlib.api.v7.message.MessageTransport;
import dev.xdpxi.xdlib.api.v7.message.Messages;

@Plugin(
    id = "xdlib",
    name = "XD's Library",
    version = Constants.VERSION + "-velocity",
    description =
        "This is a library for many uses and is included as an player counter for XDPXI mods and"
            + " modpacks!",
    url = "https://modrinth.com/plugin/xdlib",
    authors = {"XDPXI"})
public class Main {
  @Subscribe
  public void onProxyInitialization(ProxyInitializeEvent event) {
    log.info("[XDLib] - Enabling...");

    Common.init();
    MinecraftChannelIdentifier channel = MinecraftChannelIdentifier.from(MessageTransport.CHANNEL);
    Messages.setTransport(
        new MessageTransport() {
          @Override
          public void send(Object player, byte[] data) {
            ((Player) player).sendPluginMessage(channel, data);
          }

          @Override
          public Iterable<?> players(Object server) {
            return ((ProxyServer) server).getAllPlayers();
          }
        });

    log.info("[XDLib] - Enabled!");
  }
}
