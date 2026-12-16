package dev.xdpxi.xdlib.api.v7.dimension.worldgen;

/** Overall silhouette of the terrain. */
public enum TerrainShape {
  /** One solid mass under a noise driven surface height. Overworld style. */
  SURFACE,
  /** Solid floor and solid ceiling with an open cavern between. Nether style. */
  CAVERN,
  /** Separate islands floating in the void. End style. */
  ISLANDS
}
