package dev.xdpxi.xdlib.api.v7.dimension.platform;

import dev.xdpxi.xdlib.api.v7.dimension.Dimension;
import dev.xdpxi.xdlib.api.v7.dimension.DimensionId;
import java.nio.file.Path;
import java.util.Collection;

/**
 * Platform side of the Dimensions API. A backend turns registered dimensions into something the
 * game understands: a datapack (Fabric, NeoForge, Forge) or live worlds with a custom chunk
 * generator (Bukkit). Developers do not call a backend. They use {@link
 * dev.xdpxi.xdlib.api.v7.dimension.Dimensions}.
 */
public interface DimensionBackend {
  /** Short platform name for logs, such as {@code fabric} or {@code bukkit}. */
  String name();

  /** What this backend can do. */
  Capabilities capabilities();

  /** Folder where dimension JSON files are saved and loaded. */
  Path dimensionConfigDir();

  /**
   * Called after the set of registered dimensions changed, with every registered dimension. A
   * backend must handle repeated calls with the same set. It must not throw for a problem in one
   * dimension: put it in the report.
   */
  ApplyReport apply(Collection<Dimension> all);

  /**
   * Unloads the live world of a dimension, when the platform has one. Returns false when nothing
   * was loaded. Does not delete world data.
   */
  boolean unload(DimensionId id);

  /**
   * State of a dimension on this platform. Default: {@link DimensionState#UNAVAILABLE}. Backends
   * that create live worlds override this.
   */
  default DimensionState state(DimensionId id) {
    return DimensionState.UNAVAILABLE;
  }

  /**
   * Why a dimension is {@link DimensionState#UNAVAILABLE} or {@link DimensionState#FAILED}, or
   * null.
   */
  default String stateNote(DimensionId id) {
    return null;
  }

  /**
   * Moves an entity (a player on most platforms) into a dimension. {@code entity} is the platform
   * type: ServerPlayer, EntityPlayerMP, ServerPlayerEntity or a Bukkit Entity. Runs the move on the
   * server thread. Returns false when the entity or the dimension is not available. Vanilla
   * dimension ids such as {@code minecraft:overworld} also work where the platform supports them.
   */
  default boolean teleport(Object entity, DimensionId id, double x, double y, double z) {
    return false;
  }

  /**
   * Like {@link #teleport(Object, DimensionId, double, double, double)}, but puts the entity at a
   * safe spot near the dimension spawn.
   */
  default boolean teleportToSpawn(Object entity, DimensionId id) {
    return false;
  }
}
