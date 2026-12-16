package dev.xdpxi.xdlib;

import static dev.xdpxi.xdlib.Common.log;

import dev.xdpxi.xdlib.api.v7.dimension.Dimensions;
import dev.xdpxi.xdlib.dimension.BukkitDimensionBackend;
import org.bukkit.plugin.java.JavaPlugin;

public class Main extends JavaPlugin {
  private BukkitDimensionBackend dimensions;

  @Override
  public void onEnable() {
    log.info("[XDLib] - Enabling...");

    // The backend must be set before Common.init() loads dimension files.
    dimensions = new BukkitDimensionBackend(this);
    Dimensions.setBackend(dimensions);

    Common.init();

    log.info("[XDLib] - Enabled!");
  }

  @Override
  public void onDisable() {
    log.info("[XDLib] - Disabling...");

    if (dimensions != null) dimensions.shutdown();

    log.info("[XDLib] - Disabled!");
  }
}
