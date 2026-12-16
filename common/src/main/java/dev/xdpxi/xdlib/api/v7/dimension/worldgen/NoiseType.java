package dev.xdpxi.xdlib.api.v7.dimension.worldgen;

/**
 * Noise algorithm for a {@link NoiseLayer}. Native chunk generators (Bukkit) support all types.
 * Datapack backends (Fabric, NeoForge, Forge) can only sample Minecraft's own improved Perlin noise.
 * They approximate the other types and add a warning to the dimension's validation report.
 */
public enum NoiseType {
  PERLIN,
  SIMPLEX,
  VALUE,
  /** Perlin folded into sharp ridges. */
  RIDGED,
  /** Perlin folded into soft rolling billows. */
  BILLOW
}
