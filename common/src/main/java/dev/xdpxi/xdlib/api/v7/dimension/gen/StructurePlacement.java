package dev.xdpxi.xdlib.api.v7.dimension.gen;

import dev.xdpxi.xdlib.api.v7.dimension.worldgen.StructureDef;
import dev.xdpxi.xdlib.api.v7.dimension.worldgen.StructureTemplate;
import java.util.Random;

/** Vanilla style random spread placement for custom structures on native backends. */
public final class StructurePlacement {
  private StructurePlacement() {}

  /** Stable salt for a structure: the configured one or one derived from the id. */
  public static int salt(StructureDef d) {
    return d.salt != null ? d.salt : (d.id.hashCode() & 0x7fffffff);
  }

  /**
   * True when the structure has its start chunk at {@code (chunkX, chunkZ)}. The start chunk of each
   * spacing sized region is chosen at random, at least {@code separation} chunks from the region
   * edge on one side.
   */
  public static boolean startsIn(StructureDef d, long seed, int chunkX, int chunkZ) {
    int rx = Math.floorDiv(chunkX, d.spacing);
    int rz = Math.floorDiv(chunkZ, d.spacing);
    Random r = new Random(rx * 341873128712L + rz * 132897987541L + seed + salt(d));
    int range = d.spacing - d.separation;
    int sx = rx * d.spacing + r.nextInt(range);
    int sz = rz * d.spacing + r.nextInt(range);
    if (sx != chunkX || sz != chunkZ) return false;
    if (d.frequency >= 1.0) return true;
    return r.nextFloat() < d.frequency;
  }

  /** Picks a template by weight. */
  public static StructureTemplate pick(StructureDef d, Random r) {
    int total = 0;
    for (StructureTemplate t : d.templates) total += Math.max(1, t.weight);
    int roll = r.nextInt(total);
    for (StructureTemplate t : d.templates) {
      roll -= Math.max(1, t.weight);
      if (roll < 0) return t;
    }
    return d.templates.get(0);
  }
}
