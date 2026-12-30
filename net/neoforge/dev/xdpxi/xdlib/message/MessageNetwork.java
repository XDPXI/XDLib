package dev.xdpxi.xdlib.message;

import dev.xdpxi.xdlib.api.v7.message.MessageTransport;
import dev.xdpxi.xdlib.api.v7.message.Messages;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Server to client delivery of XDLib messages. The channel is optional for both sides. */
public final class MessageNetwork {
  private MessageNetwork() {}

  public static void init(IEventBus modBus) {
    modBus.addListener(
        (RegisterPayloadHandlersEvent event) ->
            event
                .registrar("1")
                .optional()
                .playToClient(
                    MessagePayload.TYPE,
                    MessagePayload.CODEC,
                    (payload, context) -> Messages.receive(payload.data())));
    Messages.setTransport(
        new MessageTransport() {
          @Override
          public void send(Object player, byte[] data) {
            ServerPlayer target = (ServerPlayer) player;
            if (target.connection.hasChannel(MessagePayload.TYPE)) {
              PacketDistributor.sendToPlayer(target, new MessagePayload(data));
            }
          }

          @Override
          public Iterable<?> players(Object server) {
            return ((MinecraftServer) server).getPlayerList().getPlayers();
          }
        });
  }
}
