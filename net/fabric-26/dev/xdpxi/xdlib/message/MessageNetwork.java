package dev.xdpxi.xdlib.message;

import dev.xdpxi.xdlib.api.v7.message.MessageTransport;
import dev.xdpxi.xdlib.api.v7.message.Messages;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** Server to client delivery of XDLib messages. Safe on a dedicated server. */
public final class MessageNetwork {
  private MessageNetwork() {}

  public static void init() {
    PayloadTypeRegistry.clientboundPlay().register(MessagePayload.TYPE, MessagePayload.CODEC);
    Messages.setTransport(
        new MessageTransport() {
          @Override
          public void send(Object player, byte[] data) {
            ServerPlayer target = (ServerPlayer) player;
            if (ServerPlayNetworking.canSend(target, MessagePayload.TYPE)) {
              ServerPlayNetworking.send(target, new MessagePayload(data));
            }
          }

          @Override
          public Iterable<?> players(Object server) {
            return ((MinecraftServer) server).getPlayerList().getPlayers();
          }
        });
  }
}
