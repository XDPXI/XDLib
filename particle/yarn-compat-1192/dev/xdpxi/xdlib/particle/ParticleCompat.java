package dev.xdpxi.xdlib.particle;

import net.minecraft.util.math.Vec3f;
import net.minecraft.util.registry.Registry;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.resource.Resource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;

/** Minecraft 1.19.2. */
final class ParticleCompat {
  private ParticleCompat() {}

  static Object type(String id) {
    Identifier key = Identifier.tryParse(id);
    return key == null ? null : Registry.PARTICLE_TYPE.getOrEmpty(key).orElse(null);
  }

  static ParticleEffect dust(int rgb, float size) {
    return new DustParticleEffect(
        new Vec3f((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f),
        size);
  }

  static void send(
      ServerWorld world,
      ServerPlayerEntity player,
      ParticleEffect particle,
      boolean forced,
      double x,
      double y,
      double z) {
    world.spawnParticles(player, particle, forced, x, y, z, 1, 0, 0, 0, 0);
  }

  static InputStream openData(ServerWorld world, String id) throws IOException {
    Identifier key = Identifier.tryParse(id);
    if (key == null) {
      throw new FileNotFoundException("Bad id: " + id);
    }
    Resource resource =
        world
            .getServer()
            .getResourceManager()
            .getResource(key)
            .orElseThrow(() -> new FileNotFoundException("No data resource: " + id));
    return resource.getInputStream();
  }
}
