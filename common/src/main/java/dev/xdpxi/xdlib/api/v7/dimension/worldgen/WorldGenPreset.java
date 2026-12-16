package dev.xdpxi.xdlib.api.v7.dimension.worldgen;

/** Starting point for {@link WorldGen}. */
public enum WorldGenPreset {
  /** Overworld style terrain, caves, ores, trees and structures. */
  OVERWORLD,
  /** Nether style terrain: floor, ceiling, lava sea, netherrack. */
  NETHER,
  /** End style terrain: floating islands in the void. */
  END,
  /** Plain, fully configurable terrain. Nothing is inherited from vanilla. */
  CUSTOM
}
