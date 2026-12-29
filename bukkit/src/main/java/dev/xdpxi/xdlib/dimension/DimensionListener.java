package dev.xdpxi.xdlib.dimension;

import dev.xdpxi.xdlib.api.v7.dimension.Dimension;
import dev.xdpxi.xdlib.api.v7.dimension.Dimensions;
import dev.xdpxi.xdlib.api.v7.dimension.WeatherSettings.Behavior;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerBedEnterEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.weather.ThunderChangeEvent;
import org.bukkit.event.weather.WeatherChangeEvent;

/** Applies bed, respawn and weather rules of dimensions to their worlds. */
final class DimensionListener implements Listener {
  private final BukkitDimensionBackend backend;

  DimensionListener(BukkitDimensionBackend backend) {
    this.backend = backend;
  }

  @EventHandler(priority = EventPriority.HIGH)
  public void onBed(PlayerBedEnterEvent e) {
    Dimension d = backend.dimensionOf(e.getBed().getWorld());
    if (d == null) return;
    if (d.type.bedWorks) {
      // The Nether and End environments refuse beds. Allow them when the dimension says so.
      if (e.getBedEnterResult() == PlayerBedEnterEvent.BedEnterResult.NOT_POSSIBLE_HERE)
        e.setUseBed(Event.Result.ALLOW);
      return;
    }
    e.setUseBed(Event.Result.DENY);
    e.setCancelled(true);
    if (d.respawn.bedExplodes) {
      Location l = e.getBed().getLocation();
      l.getWorld().createExplosion(l, 5.0f, true, true);
    }
  }

  @EventHandler(priority = EventPriority.HIGH)
  public void onRespawn(PlayerRespawnEvent e) {
    if (e.isBedSpawn() || e.isAnchorSpawn()) return;
    Dimension from = backend.dimensionOf(e.getPlayer().getWorld());
    if (from == null || from.respawn.respawnDimension == null) return;
    Dimension target = Dimensions.get(from.respawn.respawnDimension);
    World w = Bukkit.getWorld(target != null ? target.id().fileSafe() : "");
    if (w == null)
      w = Bukkit.getWorld(from.respawn.respawnDimension.replace(':', '_').replace('/', '_'));
    if (w != null) e.setRespawnLocation(w.getSpawnLocation());
  }

  @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
  public void onWeather(WeatherChangeEvent e) {
    Dimension d = backend.dimensionOf(e.getWorld());
    if (d == null) return;
    if (d.weather.behavior == Behavior.CLEAR && e.toWeatherState()) e.setCancelled(true);
    else if ((d.weather.behavior == Behavior.RAIN || d.weather.behavior == Behavior.STORM)
        && !e.toWeatherState()) e.setCancelled(true);
  }

  @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
  public void onThunder(ThunderChangeEvent e) {
    Dimension d = backend.dimensionOf(e.getWorld());
    if (d == null) return;
    if ((d.weather.behavior == Behavior.CLEAR || d.weather.behavior == Behavior.RAIN)
        && e.toThunderState()) e.setCancelled(true);
    else if (d.weather.behavior == Behavior.STORM && !e.toThunderState()) e.setCancelled(true);
  }
}
