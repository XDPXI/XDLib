package dev.xdpxi.xdlib.api.v7.dimension.platform;

/**
 * Where a dimension is in its life on the running platform. A registered definition is not a
 * dimension. Only {@link #LOADED} means the server holds a live world that players can enter.
 */
public enum DimensionState {
  /** XDLib knows the definition. The platform did not create anything yet. */
  DEFINED,
  /** The platform created the world object (level, WorldServer) but has not loaded it. */
  CREATED,
  /** The server holds the world and can generate chunks, save data and teleport players. */
  LOADED,
  /** This platform or this moment cannot provide the dimension. See the logged reason. */
  UNAVAILABLE,
  /** Creation or loading was tried and failed. See the logged reason. */
  FAILED
}
