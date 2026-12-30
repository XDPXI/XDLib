package dev.xdpxi.xdlib.api.v7.message;

import dev.xdpxi.xdlib.api.v7.gui.Gui;
import dev.xdpxi.xdlib.api.v7.gui.GuiRenderer;
import dev.xdpxi.xdlib.api.v7.gui.Hud;
import dev.xdpxi.xdlib.api.v7.gui.OverlayLayer;
import java.util.Objects;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * The message queue of the client and the delivery from the server. Queued messages show one at a
 * time, in the order they arrive, with {@link #gap} seconds between them.
 */
public final class Messages {
  private static final String OVERLAY_ID = "xdlib:messages";

  /**
   * A longer frame time means the game did not draw the HUD, so the message does not skip ahead.
   */
  private static final float MAX_FRAME_SECONDS = 0.25f;

  /** Most messages that wait at one time. A server cannot fill the memory of a client. */
  private static final int MAX_QUEUED = 64;

  /** Origin of a message that this client made itself. */
  private static final Object LOCAL = new Object();

  private static final Queue<Entry> QUEUE = new ConcurrentLinkedQueue<>();
  private static volatile MessagePlayback current;

  /** Connection that sent the message on screen, or {@link #LOCAL}. */
  private static Object currentOrigin;

  private static float cooldown;
  private static float gap = 0.5f;
  private static float soundVolume = 0.25f;
  private static long lastFrame;
  private static volatile MessageTransport transport;

  private Messages() {}

  private static final class Entry {
    final Message message;
    final Object origin;

    Entry(Message message, Object origin) {
      this.message = message;
      this.origin = origin;
    }
  }

  // ------------------------------------------------------------ client

  /**
   * Adds a copy of the message to the queue. Safe to call from any thread. Does nothing when 64
   * messages already wait.
   *
   * @throws dev.xdpxi.xdlib.api.v7.gui.GuiUnavailableException on a dedicated server
   */
  public static void show(Message message) {
    Objects.requireNonNull(message, "message");
    Gui.backend();
    enqueue(message.snapshot(null), LOCAL);
  }

  private static boolean stale(Object origin, Object connection) {
    return origin != LOCAL && origin != connection;
  }

  private static void enqueue(Message message, Object origin) {
    Object connection = Gui.backend().connection();
    // Messages of a server that the client left must not fill the queue.
    QUEUE.removeIf(entry -> stale(entry.origin, connection));
    if (QUEUE.size() < MAX_QUEUED) {
      QUEUE.add(new Entry(message, origin));
    }
    install();
  }

  /** Messages that wait for their turn. */
  public static int queueSize() {
    return QUEUE.size();
  }

  /** The message on screen, or {@code null}. */
  public static MessagePlayback current() {
    return current;
  }

  /** Removes all queued messages and the one on screen. */
  public static synchronized void clear() {
    QUEUE.clear();
    current = null;
    cooldown = 0;
  }

  /** Pause between two messages in seconds, default 0.5. */
  public static float gap() {
    return gap;
  }

  public static void gap(float seconds) {
    gap = Math.max(0, seconds);
  }

  /** Volume of typing sounds from 0 to 1, default 0.25. */
  public static float soundVolume() {
    return soundVolume;
  }

  public static void soundVolume(float volume) {
    soundVolume = Math.max(0, Math.min(1, volume));
  }

  private static synchronized void install() {
    if (!Hud.isRegistered(OVERLAY_ID)) {
      lastFrame = System.nanoTime();
      Hud.overlay(OVERLAY_ID)
          .layer(OverlayLayer.TOP)
          .render((renderer, context) -> frame(renderer, System.nanoTime()))
          .register();
    }
  }

  private static void frame(GuiRenderer renderer, long now) {
    float delta = (now - lastFrame) / 1e9f;
    lastFrame = now;
    if (Gui.backend().isPaused()) {
      delta = 0;
    }
    advance(renderer, Math.min(delta, MAX_FRAME_SECONDS));
  }

  /** Advances the queue by {@code delta} seconds and draws the current message. */
  static synchronized void advance(GuiRenderer renderer, float delta) {
    Object connection = Gui.backend().connection();
    if (current != null && stale(currentOrigin, connection)) {
      current = null;
    }
    if (cooldown > 0) {
      cooldown -= delta;
      return;
    }
    if (current == null) {
      Entry next = QUEUE.poll();
      // Messages of a server that the client left are not shown on the next one.
      while (next != null && stale(next.origin, connection)) {
        next = QUEUE.poll();
      }
      if (next == null) {
        return;
      }
      current = next.message.play();
      currentOrigin = next.origin;
    }
    try {
      current.render(renderer, delta);
    } catch (RuntimeException e) {
      System.err.println("[XDLib] Dropped a message that failed to draw: " + e);
      current = null;
      return;
    }
    if (current.isFinished()) {
      current = null;
      cooldown = gap;
    }
  }

  // ------------------------------------------------------------ network

  /** Called by the loader entry point. Not for mods. */
  public static void setTransport(MessageTransport newTransport) {
    transport = newTransport;
  }

  /**
   * Called by the loader when a payload arrives on the client. Bad data is logged and dropped, so a
   * server cannot crash the client with it.
   */
  public static void receive(byte[] data) {
    try {
      Message message = MessageCodec.decode(data);
      Object connection = Gui.backend().connection();
      if (connection != null) {
        enqueue(message, connection);
      }
    } catch (RuntimeException e) {
      System.err.println("[XDLib] Dropped a bad message from the server: " + e);
    }
  }

  private static MessageTransport transport() {
    MessageTransport t = transport;
    if (t == null) {
      throw new IllegalStateException("No message transport: XDLib cannot send messages here");
    }
    return t;
  }

  /** Server side: sends a message to one player. */
  public static void send(Object player, Message message) {
    Objects.requireNonNull(player, "player");
    transport().send(player, MessageCodec.encode(message));
  }

  /** Server side: sends a message to several players. */
  public static void send(Iterable<?> players, Message message) {
    byte[] data = MessageCodec.encode(message);
    for (Object player : players) {
      transport().send(player, data);
    }
  }

  /** Server side: sends a message to every player of the server. */
  public static void sendToAll(Object server, Message message) {
    send(transport().players(server), message);
  }
}
