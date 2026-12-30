package dev.xdpxi.xdlib.api.v7.message;

/** Loader specific half of server to client delivery. XDLib installs one. Not for mods. */
public interface MessageTransport {
  /** Network channel of the messages. */
  String CHANNEL = "xdlib:message";

  /**
   * Sends the payload to one player. Does nothing when the client cannot receive it.
   *
   * @param player native server player object
   * @throws ClassCastException when the object is not a player of this platform
   */
  void send(Object player, byte[] data);

  /**
   * @param server native server object
   * @return every online player of the server
   */
  Iterable<?> players(Object server);
}
