package dev.xdpxi.xdlib.message;

import dev.xdpxi.xdlib.api.v7.message.MessageTransport;
import dev.xdpxi.xdlib.api.v7.message.Messages;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlerEvent;

/** Server to client delivery of XDLib messages. The channel is optional for both sides. */
public final class MessageNetwork {
  private static final ResourceLocation ID =
      ResourceLocation.tryParse(MessageTransport.CHANNEL);

  private record Payload(byte[] data) implements CustomPacketPayload {
    static Payload read(FriendlyByteBuf buf) {
      byte[] bytes = new byte[buf.readableBytes()];
      buf.readBytes(bytes);
      return new Payload(bytes);
    }

    @Override
    public void write(FriendlyByteBuf buf) {
      buf.writeBytes(data);
    }

    @Override
    public ResourceLocation id() {
      return ID;
    }
  }

  private MessageNetwork() {}

  public static void init(IEventBus modBus) {
    modBus.addListener(
        (RegisterPayloadHandlerEvent event) ->
            event
                .registrar("xdlib")
                .optional()
                .play(
                    ID,
                    Payload::read,
                    handler ->
                        handler.client((payload, context) -> Messages.receive(payload.data()))));
    Messages.setTransport(
        new MessageTransport() {
          @Override
          public void send(Object player, byte[] data) {
            ServerPlayer target = (ServerPlayer) player;
            if (target.connection.isConnected(ID)) {
              PacketDistributor.PLAYER.with(target).send(new Payload(data));
            }
          }

          @Override
          public Iterable<?> players(Object server) {
            return ((MinecraftServer) server).getPlayerList().getPlayers();
          }
        });
  }
}
