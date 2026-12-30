package dev.xdpxi.xdlib.particle;

import dev.xdpxi.xdlib.api.v7.particle.Vec3;
import dev.xdpxi.xdlib.api.v7.particle.spi.ParticleSpawner;
import java.io.IOException;
import java.io.InputStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/** Particle backend for Minecraft with Mojang names. */
public final class PlatformParticles implements ParticleSpawner {
  @Override
  public void checkWorld(Object world) {
    if (!(world instanceof ServerLevel)) {
      throw new IllegalArgumentException("Particle effects need a ServerLevel, not " + world);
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
    if (value instanceof ParticleOptions) {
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
    ServerLevel level = (ServerLevel) world;
    for (ServerPlayer player : level.players()) {
      ParticleCompat.send(level, player, (ParticleOptions) particle, forced, x, y, z);
    }
  }

  @Override
  public Vec3 position(Object position) {
    if (position instanceof net.minecraft.world.phys.Vec3) {
      net.minecraft.world.phys.Vec3 v = (net.minecraft.world.phys.Vec3) position;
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
    return new float[] {e.getYRot(), e.getXRot()};
  }

  @Override
  public boolean isRemoved(Object entity) {
    return ((Entity) entity).isRemoved();
  }

  @Override
  public InputStream openData(Object world, String id) throws IOException {
    return ParticleCompat.openData((ServerLevel) world, id);
  }
}
