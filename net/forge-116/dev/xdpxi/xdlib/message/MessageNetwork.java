package dev.xdpxi.xdlib.message;

import dev.xdpxi.xdlib.api.v7.message.MessageTransport;
import dev.xdpxi.xdlib.api.v7.message.Messages;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraftforge.fml.network.NetworkRegistry;
import net.minecraftforge.fml.network.PacketDistributor;
import net.minecraftforge.fml.network.simple.SimpleChannel;

/** Server to client delivery of XDLib messages. The channel is optional for both sides. */
public final class MessageNetwork {
  private MessageNetwork() {}

  public static void init() {
    SimpleChannel channel =
        NetworkRegistry.newSimpleChannel(
            new ResourceLocation("xdlib", "message"), () -> "1", version -> true, version -> true);
    channel.registerMessage(
        0,
        byte[].class,
        (data, buf) -> buf.writeBytes(data),
        (PacketBuffer buf) -> {
          byte[] bytes = new byte[buf.readableBytes()];
          buf.readBytes(bytes);
          return bytes;
        },
        (data, context) -> {
          Messages.receive(data);
          context.get().setPacketHandled(true);
        });
    Messages.setTransport(
        new MessageTransport() {
          @Override
          public void send(Object player, byte[] data) {
            ServerPlayerEntity target = (ServerPlayerEntity) player;
            if (channel.isRemotePresent(target.connection.connection)) {
              channel.send(PacketDistributor.PLAYER.with(() -> target), data);
            }
          }

          @Override
          public Iterable<?> players(Object server) {
            return ((MinecraftServer) server).getPlayerList().getPlayers();
          }
        });
  }
}
