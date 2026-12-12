package dev.xdpxi.xdlib;

import static dev.xdpxi.xdlib.Common.log;

import dev.xdpxi.xdlib.api.v7.gui.backend.GuiClient;

/** Client only start up. Loaded only when the game runs on a client. */
final class ClientInit {
  private ClientInit() {}

  static void init() {
    log.info("[XDLib] - Testing window API (v7)...");
    dev.xdpxi.xdlib.api.v7.WindowProvider.init();

    GuiClient.init();
  }

  static void loadComplete() {
    GuiClient.loadComplete();
  }
}
