package dev.xdpxi.xdlib.api.v7.particle.spi;

import dev.xdpxi.xdlib.api.v7.particle.Vec3;
import java.io.IOException;
import java.io.InputStream;

/**
 * Platform half of the particle API. XDLib installs one for each loader. Not for mods.
 *
 * <p>All "Object" values are native objects of the platform. All methods except {@link #checkWorld}
 * and {@link #particle} run on the server thread.
 */
public interface ParticleSpawner {
  /**
   * @throws IllegalArgumentException when the object is not a server world
   */
  void checkWorld(Object world);

  /**
   * @param particle native particle, native particle type, or an id such as {@code minecraft:flame}
   * @return the value that {@link #spawn} accepts
   * @throws IllegalArgumentException when the particle is unknown or needs extra data
   */
  Object particle(Object world, Object particle);

  /** A coloured dust particle. */
  Object dust(int rgb, float size);

  /** Sends one particle to the players of the world. */
  void spawn(Object world, Object particle, double x, double y, double z, boolean forced);

  /**
   * @return the position of a native vector or block position
   * @throws IllegalArgumentException for other objects
   */
  Vec3 position(Object position);

  Vec3 entityPosition(Object entity, boolean eyes);

  /** Yaw and pitch of the entity in degrees. */
  float[] entityRotation(Object entity);

  boolean isRemoved(Object entity);

  /** Opens {@code data/<namespace>/<path>} of the loaded data packs and mods. */
  InputStream openData(Object world, String id) throws IOException;
}
