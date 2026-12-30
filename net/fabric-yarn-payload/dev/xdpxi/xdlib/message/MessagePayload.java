package dev.xdpxi.xdlib.message;

import dev.xdpxi.xdlib.api.v7.message.MessageTransport;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** The message bytes, sent without a length prefix so that plugin servers can produce them. */
public record MessagePayload(byte[] data) implements CustomPayload {
  public static final CustomPayload.Id<MessagePayload> ID =
      new CustomPayload.Id<>(Identifier.tryParse(MessageTransport.CHANNEL));

  public static final PacketCodec<RegistryByteBuf, MessagePayload> CODEC =
      PacketCodec.of(
          (payload, buf) -> buf.writeBytes(payload.data),
          buf -> {
            byte[] bytes = new byte[buf.readableBytes()];
            buf.readBytes(bytes);
            return new MessagePayload(bytes);
          });

  @Override
  public CustomPayload.Id<MessagePayload> getId() {
    return ID;
  }
}
