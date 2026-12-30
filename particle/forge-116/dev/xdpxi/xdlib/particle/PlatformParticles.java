package dev.xdpxi.xdlib.particle;

import dev.xdpxi.xdlib.api.v7.particle.Vec3;
import dev.xdpxi.xdlib.api.v7.particle.spi.ParticleSpawner;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.particles.IParticleData;
import net.minecraft.particles.RedstoneParticleData;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.registry.Registry;
import net.minecraft.world.server.ServerWorld;

/** Particle backend for Forge 1.16.5. */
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
      ResourceLocation key = ResourceLocation.tryParse((String) particle);
      value = key == null ? null : Registry.PARTICLE_TYPE.getOptional(key).orElse(null);
      if (value == null) {
        throw new IllegalArgumentException("Unknown particle: " + particle);
      }
    }
    if (value instanceof IParticleData) {
      return value;
    }
    throw new IllegalArgumentException(
        "Not a particle, or a particle type that needs data: " + particle);
  }

  @Override
  public Object dust(int rgb, float size) {
    return new RedstoneParticleData(
        (rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f, size);
  }

  @Override
  public void spawn(Object world, Object particle, double x, double y, double z, boolean forced) {
    ServerWorld server = (ServerWorld) world;
    for (ServerPlayerEntity player : server.players()) {
      server.sendParticles(player, (IParticleData) particle, forced, x, y, z, 1, 0, 0, 0, 0);
    }
  }

  @Override
  public Vec3 position(Object position) {
    if (position instanceof Vector3d) {
      Vector3d v = (Vector3d) position;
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
    return new float[] {e.yRot, e.xRot};
  }

  @Override
  public boolean isRemoved(Object entity) {
    return ((Entity) entity).removed;
  }

  @Override
  public InputStream openData(Object world, String id) throws IOException {
    ResourceLocation key = ResourceLocation.tryParse(id);
    if (key == null) {
      throw new FileNotFoundException("Bad id: " + id);
    }
    return ((ServerWorld) world)
        .getServer()
        .getDataPackRegistries()
        .getResourceManager()
        .getResource(key)
        .getInputStream();
  }
}
