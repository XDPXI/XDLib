package dev.xdpxi.xdlib;

import dev.xdpxi.xdlib.api.v7.Log;

public class Common {
  public static final Log log = Log.create(Constants.MOD_ID);

  public static void init() {
    try {
      dev.xdpxi.xdlib.api.v7.dimension.Dimensions.bootstrap();
    } catch (Throwable t) {
      log.error("[XDLib] Dimensions bootstrap failed", t);
    }
  }
}
