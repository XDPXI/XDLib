package dev.xdpxi.xdlib.message;

import dev.xdpxi.xdlib.api.v7.message.MessageTransport;
import dev.xdpxi.xdlib.api.v7.message.Messages;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

/** Server to client delivery of XDLib messages. Safe on a dedicated server. */
public final class MessageNetwork {
  static final Identifier ID = Identifier.tryParse(MessageTransport.CHANNEL);

  private MessageNetwork() {}

  public static void init() {
    Messages.setTransport(
        new MessageTransport() {
          @Override
          public void send(Object player, byte[] data) {
            ServerPlayerEntity target = (ServerPlayerEntity) player;
            if (ServerPlayNetworking.canSend(target, ID)) {
              PacketByteBuf buf = PacketByteBufs.create();
              buf.writeBytes(data);
              ServerPlayNetworking.send(target, ID, buf);
            }
          }

          @Override
          public Iterable<?> players(Object server) {
            return ((MinecraftServer) server).getPlayerManager().getPlayerList();
          }
        });
  }
}
