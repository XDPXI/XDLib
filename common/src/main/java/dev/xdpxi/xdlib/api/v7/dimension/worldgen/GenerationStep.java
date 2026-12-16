package dev.xdpxi.xdlib.api.v7.dimension.worldgen;

/** Vanilla decoration steps, in generation order. */
public enum GenerationStep {
  RAW_GENERATION,
  LAKES,
  LOCAL_MODIFICATIONS,
  UNDERGROUND_STRUCTURES,
  SURFACE_STRUCTURES,
  STRONGHOLDS,
  UNDERGROUND_ORES,
  UNDERGROUND_DECORATION,
  FLUID_SPRINGS,
  VEGETAL_DECORATION,
  TOP_LAYER_MODIFICATION
}
