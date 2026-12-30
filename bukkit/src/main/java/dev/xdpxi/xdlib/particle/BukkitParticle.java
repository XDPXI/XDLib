package dev.xdpxi.xdlib.particle;

import java.util.Objects;
import org.bukkit.Particle;

/**
 * A Bukkit particle with its data, for particles such as {@code BLOCK} or {@code ITEM}. Pass it
 * where an effect accepts a particle.
 */
public final class BukkitParticle {
  private final Particle particle;
  private final Object data;

  private BukkitParticle(Particle particle, Object data) {
    this.particle = particle;
    this.data = data;
  }

  /**
   * @param data value of the type that {@code particle.getDataType()} names, or null
   */
  public static BukkitParticle of(Particle particle, Object data) {
    Objects.requireNonNull(particle, "particle");
    Class<?> type = particle.getDataType();
    if (data == null ? type != Void.class : !type.isInstance(data)) {
      throw new IllegalArgumentException(particle + " needs data of " + type.getSimpleName());
    }
    return new BukkitParticle(particle, data);
  }

  public Particle particle() {
    return particle;
  }

  public Object data() {
    return data;
  }
}
