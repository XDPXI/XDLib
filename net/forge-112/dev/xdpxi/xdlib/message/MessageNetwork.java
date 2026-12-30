package dev.xdpxi.xdlib.message;

import dev.xdpxi.xdlib.api.v7.message.MessageTransport;
import dev.xdpxi.xdlib.api.v7.message.Messages;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;

/** Server to client delivery of XDLib messages. */
public final class MessageNetwork {
  /** Packet with the message bytes. */
  public static final class Packet implements IMessage {
    private byte[] data = new byte[0];

    public Packet() {}

    Packet(byte[] data) {
      this.data = data;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
      data = new byte[buf.readableBytes()];
      buf.readBytes(data);
    }

    @Override
    public void toBytes(ByteBuf buf) {
      buf.writeBytes(data);
    }
  }

  /** Client side handler. */
  public static final class Handler implements IMessageHandler<Packet, IMessage> {
    @Override
    public IMessage onMessage(Packet packet, MessageContext context) {
      Messages.receive(packet.data);
      return null;
    }
  }

  private MessageNetwork() {}

  public static void init() {
    SimpleNetworkWrapper channel =
        NetworkRegistry.INSTANCE.newSimpleChannel(MessageTransport.CHANNEL);
    channel.registerMessage(Handler.class, Packet.class, 0, Side.CLIENT);
    Messages.setTransport(
        new MessageTransport() {
          @Override
          public void send(Object player, byte[] data) {
            channel.sendTo(new Packet(data), (EntityPlayerMP) player);
          }

          @Override
          public Iterable<?> players(Object server) {
            return ((MinecraftServer) server).getPlayerList().getPlayers();
          }
        });
  }
}
