package dev.xdpxi.xdlib.particle;

import dev.xdpxi.xdlib.api.v7.particle.Vec3;
import dev.xdpxi.xdlib.api.v7.particle.spi.ParticleSpawner;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.WorldServer;

/**
 * Particle backend for Forge 1.12.2. This version has no particle registry: use an {@code
 * EnumParticleTypes} or its command name. Dust has a colour but no size.
 */
public final class PlatformParticles implements ParticleSpawner {
  private static final class Colour {
    final float r;
    final float g;
    final float b;

    Colour(int rgb) {
      // The client reads a red of exactly 0 as full red.
      r = Math.max(0.00001f, (rgb >> 16 & 255) / 255f);
      g = (rgb >> 8 & 255) / 255f;
      b = (rgb & 255) / 255f;
    }
  }

  @Override
  public void checkWorld(Object world) {
    if (!(world instanceof WorldServer)) {
      throw new IllegalArgumentException("Particle effects need a WorldServer, not " + world);
    }
  }

  @Override
  public Object particle(Object world, Object particle) {
    Object value = particle;
    if (particle instanceof String) {
      value = byName((String) particle);
    }
    if (value instanceof EnumParticleTypes
        && ((EnumParticleTypes) value).getArgumentCount() == 0) {
      return value;
    }
    if (value instanceof Colour) {
      return value;
    }
    throw new IllegalArgumentException("Unknown particle, or one that needs data: " + particle);
  }

  private static EnumParticleTypes byName(String id) {
    String name = id.startsWith("minecraft:") ? id.substring(10) : id;
    String enumName = name.toUpperCase(Locale.ROOT);
    for (EnumParticleTypes type : EnumParticleTypes.values()) {
      if (type.getParticleName().equalsIgnoreCase(name) || type.name().equals(enumName)) {
        return type;
      }
    }
    return null;
  }

  @Override
  public Object dust(int rgb, float size) {
    return new Colour(rgb);
  }

  @Override
  public void spawn(Object world, Object particle, double x, double y, double z, boolean forced) {
    WorldServer server = (WorldServer) world;
    for (EntityPlayer player : server.playerEntities) {
      EntityPlayerMP target = (EntityPlayerMP) player;
      if (particle instanceof Colour) {
        Colour c = (Colour) particle;
        server.spawnParticle(
            target, EnumParticleTypes.REDSTONE, forced, x, y, z, 0, c.r, c.g, c.b, 1);
      } else {
        server.spawnParticle(
            target, (EnumParticleTypes) particle, forced, x, y, z, 1, 0, 0, 0, 0);
      }
    }
  }

  @Override
  public Vec3 position(Object position) {
    if (position instanceof Vec3d) {
      Vec3d v = (Vec3d) position;
      return new Vec3(v.x, v.y, v.z);
    }
    if (position instanceof BlockPos) {
      BlockPos p = (BlockPos) position;
      return new Vec3(p.getX(), p.getY(), p.getZ());
    }
    throw new IllegalArgumentException("Not a position: " + position);
  }

  @Override
  public Vec3 entityPosition(Object entity, boolean eyes) {
    Entity e = (Entity) entity;
    return new Vec3(e.posX, eyes ? e.posY + e.getEyeHeight() : e.posY, e.posZ);
  }

  @Override
  public float[] entityRotation(Object entity) {
    Entity e = (Entity) entity;
    return new float[] {e.rotationYaw, e.rotationPitch};
  }

  @Override
  public boolean isRemoved(Object entity) {
    return ((Entity) entity).isDead;
  }

  @Override
  public InputStream openData(Object world, String id) throws IOException {
    int colon = id.indexOf(':');
    String path =
        "/data/"
            + (colon < 0 ? "minecraft" : id.substring(0, colon))
            + "/"
            + id.substring(colon + 1);
    InputStream in = PlatformParticles.class.getResourceAsStream(path);
    if (in == null) {
      throw new FileNotFoundException("No data resource: " + id);
    }
    return in;
  }
}
