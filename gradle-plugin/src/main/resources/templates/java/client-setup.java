
  // Fires only on a client.
  private void onClientSetup(
      @setupEvent@ event) {
    XdlibStart.start(new @clientEntrypoint@(), event);
  }
