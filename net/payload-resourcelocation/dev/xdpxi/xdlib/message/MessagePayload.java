package dev.xdpxi.xdlib.message;

import dev.xdpxi.xdlib.api.v7.message.MessageTransport;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** The message bytes, sent without a length prefix so that plugin servers can produce them. */
public record MessagePayload(byte[] data) implements CustomPacketPayload {
  public static final CustomPacketPayload.Type<MessagePayload> TYPE =
      new CustomPacketPayload.Type<>(ResourceLocation.tryParse(MessageTransport.CHANNEL));

  public static final StreamCodec<RegistryFriendlyByteBuf, MessagePayload> CODEC =
      StreamCodec.ofMember(
          (payload, buf) -> buf.writeBytes(payload.data),
          buf -> {
            byte[] bytes = new byte[buf.readableBytes()];
            buf.readBytes(bytes);
            return new MessagePayload(bytes);
          });

  @Override
  public CustomPacketPayload.Type<MessagePayload> type() {
    return TYPE;
  }
}
