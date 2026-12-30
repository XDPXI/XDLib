package dev.xdpxi.xdlib.particle;

import dev.xdpxi.xdlib.api.v7.particle.Vec3;
import dev.xdpxi.xdlib.api.v7.particle.spi.ParticleSpawner;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;

/** Particle backend for Bukkit, Spigot and Paper. */
public final class PlatformParticles implements ParticleSpawner {
  @Override
  public void checkWorld(Object world) {
    if (!(world instanceof World)) {
      throw new IllegalArgumentException("Particle effects need a Bukkit World, not " + world);
    }
  }

  @Override
  public Object particle(Object world, Object particle) {
    if (particle instanceof BukkitParticle) {
      return particle;
    }
    if (particle instanceof Particle) {
      return BukkitParticle.of((Particle) particle, null);
    }
    if (particle instanceof String) {
      String name = (String) particle;
      if (name.startsWith("minecraft:")) {
        name = name.substring(10);
      }
      return BukkitParticle.of(Particle.valueOf(name.toUpperCase(Locale.ROOT)), null);
    }
    throw new IllegalArgumentException("Not a particle: " + particle);
  }

  @Override
  public Object dust(int rgb, float size) {
    return BukkitParticle.of(dustParticle(), new Particle.DustOptions(Color.fromRGB(rgb), size));
  }

  private static Particle dustParticle() {
    // Renamed from REDSTONE to DUST in 1.20.5.
    try {
      return Particle.valueOf("DUST");
    } catch (IllegalArgumentException e) {
      return Particle.valueOf("REDSTONE");
    }
  }

  @Override
  public void spawn(Object world, Object particle, double x, double y, double z, boolean forced) {
    BukkitParticle p = (BukkitParticle) particle;
    ((World) world).spawnParticle(p.particle(), x, y, z, 1, 0, 0, 0, 0, p.data(), forced);
  }

  @Override
  public Vec3 position(Object position) {
    if (position instanceof Location) {
      Location l = (Location) position;
      return new Vec3(l.getX(), l.getY(), l.getZ());
    }
    if (position instanceof Vector) {
      Vector v = (Vector) position;
      return new Vec3(v.getX(), v.getY(), v.getZ());
    }
    throw new IllegalArgumentException("Not a position: " + position);
  }

  @Override
  public Vec3 entityPosition(Object entity, boolean eyes) {
    return position(
        eyes && entity instanceof LivingEntity
            ? ((LivingEntity) entity).getEyeLocation()
            : ((Entity) entity).getLocation());
  }

  @Override
  public float[] entityRotation(Object entity) {
    Location location = ((Entity) entity).getLocation();
    return new float[] {location.getYaw(), location.getPitch()};
  }

  @Override
  public boolean isRemoved(Object entity) {
    return !((Entity) entity).isValid();
  }

  /** Bukkit has no data pack reader, so this reads {@code data/...} from the plugin jars. */
  @Override
  public InputStream openData(Object world, String id) throws IOException {
    int colon = id.indexOf(':');
    String path =
        "data/"
            + (colon < 0 ? "minecraft" : id.substring(0, colon))
            + "/"
            + id.substring(colon + 1);
    for (Plugin plugin : Bukkit.getPluginManager().getPlugins()) {
      InputStream in = plugin.getResource(path);
      if (in != null) {
        return in;
      }
    }
    throw new FileNotFoundException("No data resource: " + id);
  }
}
