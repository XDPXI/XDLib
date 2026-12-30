package dev.xdpxi.xdlib.message;

import dev.xdpxi.xdlib.api.v7.message.MessageTransport;
import dev.xdpxi.xdlib.api.v7.message.Messages;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

/** Server to client delivery of XDLib messages. Safe on a dedicated server. */
public final class MessageNetwork {
  private MessageNetwork() {}

  public static void init() {
    PayloadTypeRegistry.playS2C().register(MessagePayload.ID, MessagePayload.CODEC);
    Messages.setTransport(
        new MessageTransport() {
          @Override
          public void send(Object player, byte[] data) {
            ServerPlayerEntity target = (ServerPlayerEntity) player;
            if (ServerPlayNetworking.canSend(target, MessagePayload.ID)) {
              ServerPlayNetworking.send(target, new MessagePayload(data));
            }
          }

          @Override
          public Iterable<?> players(Object server) {
            return ((MinecraftServer) server).getPlayerManager().getPlayerList();
          }
        });
  }
}
