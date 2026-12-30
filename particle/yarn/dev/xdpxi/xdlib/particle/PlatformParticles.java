package dev.xdpxi.xdlib.particle;

import dev.xdpxi.xdlib.api.v7.particle.Vec3;
import dev.xdpxi.xdlib.api.v7.particle.spi.ParticleSpawner;
import java.io.IOException;
import java.io.InputStream;
import net.minecraft.entity.Entity;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** Particle backend for Fabric with Yarn names. */
public final class PlatformParticles implements ParticleSpawner {
  @Override
  public void checkWorld(Object world) {
    if (!(world instanceof ServerWorld)) {
      throw new IllegalArgumentException("Particle effects need a ServerWorld, not " + world);
    }
  }

  @Override
  public Object particle(Object world, Object particle) {
    Object value = particle;
    if (particle instanceof String) {
      value = ParticleCompat.type((String) particle);
      if (value == null) {
        throw new IllegalArgumentException("Unknown particle: " + particle);
      }
    }
    if (value instanceof ParticleEffect) {
      return value;
    }
    throw new IllegalArgumentException(
        "Not a particle, or a particle type that needs data: " + particle);
  }

  @Override
  public Object dust(int rgb, float size) {
    return ParticleCompat.dust(rgb, size);
  }

  @Override
  public void spawn(Object world, Object particle, double x, double y, double z, boolean forced) {
    ServerWorld server = (ServerWorld) world;
    for (ServerPlayerEntity player : server.getPlayers()) {
      ParticleCompat.send(server, player, (ParticleEffect) particle, forced, x, y, z);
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
    return new Vec3(e.getX(), eyes ? e.getEyeY() : e.getY(), e.getZ());
  }

  @Override
  public float[] entityRotation(Object entity) {
    Entity e = (Entity) entity;
    return new float[] {e.getYaw(), e.getPitch()};
  }

  @Override
  public boolean isRemoved(Object entity) {
    return ((Entity) entity).isRemoved();
  }

  @Override
  public InputStream openData(Object world, String id) throws IOException {
    return ParticleCompat.openData((ServerWorld) world, id);
  }
}
