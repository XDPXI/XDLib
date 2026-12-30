package dev.xdpxi.xdlib.particle;

import dev.xdpxi.xdlib.api.v7.particle.Vec3;
import dev.xdpxi.xdlib.api.v7.particle.spi.ParticleSpawner;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.play.server.S2APacketParticles;
import net.minecraft.world.WorldServer;

/**
 * Particle backend for Forge 1.7.10. Particles have names only, for example {@code flame} or {@code
 * happyVillager}, and the server cannot check them. Dust has a colour but no size.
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
    if (particle instanceof Colour) {
      return particle;
    }
    if (particle instanceof String && !((String) particle).isEmpty()) {
      String name = (String) particle;
      return name.startsWith("minecraft:") ? name.substring(10) : name;
    }
    throw new IllegalArgumentException("Minecraft 1.7.10 needs a particle name: " + particle);
  }

  @Override
  public Object dust(int rgb, float size) {
    return new Colour(rgb);
  }

  @Override
  public void spawn(Object world, Object particle, double x, double y, double z, boolean forced) {
    double range = forced ? 512 : 32;
    S2APacketParticles packet;
    if (particle instanceof Colour) {
      Colour c = (Colour) particle;
      packet =
          new S2APacketParticles(
              "reddust", (float) x, (float) y, (float) z, c.r, c.g, c.b, 1, 0);
    } else {
      packet =
          new S2APacketParticles(
              (String) particle, (float) x, (float) y, (float) z, 0, 0, 0, 0, 1);
    }
    for (Object player : ((WorldServer) world).playerEntities) {
      EntityPlayerMP target = (EntityPlayerMP) player;
      if (target.getDistanceSq(x, y, z) <= range * range) {
        target.playerNetServerHandler.sendPacket(packet);
      }
    }
  }

  @Override
  public Vec3 position(Object position) {
    if (position instanceof net.minecraft.util.Vec3) {
      net.minecraft.util.Vec3 v = (net.minecraft.util.Vec3) position;
      return new Vec3(v.xCoord, v.yCoord, v.zCoord);
    }
    throw new IllegalArgumentException("Not a position: " + position);
  }

  @Override
  public Vec3 entityPosition(Object entity, boolean eyes) {
    Entity e = (Entity) entity;
    // The server position of a player is at the feet.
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
