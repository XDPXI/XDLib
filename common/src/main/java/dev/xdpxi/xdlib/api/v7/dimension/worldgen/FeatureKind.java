package dev.xdpxi.xdlib.api.v7.dimension.worldgen;

public enum FeatureKind {
  /** Tree with a straight trunk and blob foliage. */
  TREE,
  /** Ore vein. */
  ORE,
  /** Patch of plants, flowers or grass. */
  PATCH,
  /** Fluid lake. */
  LAKE,
  /** Fluid spring in a cave wall. */
  SPRING,
  /** Existing placed feature id from vanilla or another mod. Datapack backends only. */
  VANILLA,
  /** Raw configured feature JSON given by the developer. Datapack backends only. */
  CUSTOM
}
