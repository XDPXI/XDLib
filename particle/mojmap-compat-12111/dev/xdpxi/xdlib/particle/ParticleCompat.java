package dev.xdpxi.xdlib.particle;

import net.minecraft.core.registries.BuiltInRegistries;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.Resource;

/** Minecraft 1.21.11 and 26.x. */
final class ParticleCompat {
  private ParticleCompat() {}

  static Object type(String id) {
    Identifier key = Identifier.tryParse(id);
    return key == null ? null : BuiltInRegistries.PARTICLE_TYPE.getOptional(key).orElse(null);
  }

  static ParticleOptions dust(int rgb, float size) {
    return new DustParticleOptions(rgb, size);
  }

  static void send(
      ServerLevel level,
      ServerPlayer player,
      ParticleOptions particle,
      boolean forced,
      double x,
      double y,
      double z) {
    level.sendParticles(player, particle, forced, false, x, y, z, 1, 0, 0, 0, 0);
  }

  static InputStream openData(ServerLevel level, String id) throws IOException {
    Identifier key = Identifier.tryParse(id);
    if (key == null) {
      throw new FileNotFoundException("Bad id: " + id);
    }
    Resource resource =
        level
            .getServer()
            .getResourceManager()
            .getResource(key)
            .orElseThrow(() -> new FileNotFoundException("No data resource: " + id));
    return resource.open();
  }
}
