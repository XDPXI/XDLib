package dev.xdpxi.xdlib.message;

import dev.xdpxi.xdlib.api.v7.message.Messages;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/** Receives messages from the server. */
public final class MessageNetworkClient {
  private MessageNetworkClient() {}

  public static void init() {
    ClientPlayNetworking.registerGlobalReceiver(
        MessagePayload.TYPE, (payload, context) -> Messages.receive(payload.data()));
  }
}
