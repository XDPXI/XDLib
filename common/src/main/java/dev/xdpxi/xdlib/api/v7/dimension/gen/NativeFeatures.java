package dev.xdpxi.xdlib.api.v7.dimension.gen;

import dev.xdpxi.xdlib.api.v7.dimension.Dimension;
import dev.xdpxi.xdlib.api.v7.dimension.worldgen.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Places features (trees, ores, plants, lakes, springs) for native chunk generators. */
public final class NativeFeatures {
  private static final String AIR = "minecraft:air";

  private final Dimension dim;
  private final TerrainSampler sampler;
  private final long seed;

  public NativeFeatures(Dimension dim, TerrainSampler sampler, long worldSeed) {
    this.dim = dim;
    this.sampler = sampler;
    this.seed = dim.worldGen.seed != null ? dim.worldGen.seed : worldSeed;
  }

  /** Features that apply to a biome: dimension features plus the biome's own. */
  public List<FeatureDef> featuresFor(BiomeDef biome) {
    List<FeatureDef> out = new ArrayList<>();
    for (FeatureDef f : dim.worldGen.features.features)
      if (f.biomes.isEmpty() || f.biomes.contains(biome.id)) out.add(f);
    if (biome.features != null)
      for (FeatureDef f : biome.features.features)
        if (f.biomes.isEmpty() || f.biomes.contains(biome.id)) out.add(f);
    return out;
  }

  /** Populates the chunk. All writes go through {@code world} and stay inside its bounds. */
  public void populate(BlockAccess world, int chunkX, int chunkZ) {
    int cx = (chunkX << 4) + 8, cz = (chunkZ << 4) + 8;
    BiomeDef biome = sampler.biomeAt(cx, cz);
    List<FeatureDef> list = featuresFor(biome);
    // Group by generation step so lakes come before trees, like vanilla.
    for (GenerationStep step : GenerationStep.values()) {
      int idx = 0;
      for (FeatureDef f : list) {
        idx++;
        if (f.effectiveStep() != step) continue;
        if (f.kind == FeatureKind.VANILLA || f.kind == FeatureKind.CUSTOM) continue;
        Random r = new Random(mix(seed, chunkX, chunkZ, idx * 31 + step.ordinal()));
        place(world, f, r, chunkX, chunkZ, idx);
      }
    }
  }

  private static long mix(long seed, int cx, int cz, int salt) {
    long h = seed ^ (cx * 341873128712L) ^ (cz * 132897987541L) ^ (salt * 0x9E3779B97F4A7C15L);
    h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
    h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
    return h ^ (h >>> 31);
  }

  private void place(BlockAccess w, FeatureDef f, Random r, int chunkX, int chunkZ, int idx) {
    Placement p = f.placement;
    if (p.rarity > 0 && r.nextInt(p.rarity) != 0) return;
    int n = p.countMax != null ? p.count + r.nextInt(p.countMax - p.count + 1) : p.count;
    LayerNoise gate = null;
    if (p.noiseThreshold != null) {
      NoiseLayer l = NoiseLayer.of(NoiseType.PERLIN, 0.02, 1);
      l.seedOffset = 3000 + idx;
      gate = new LayerNoise(l, 1.0, seed);
    }
    for (int i = 0; i < n; i++) {
      int x = (chunkX << 4) + 8 + r.nextInt(16);
      int z = (chunkZ << 4) + 8 + r.nextInt(16);
      if (gate != null && gate.sample(x, 0, z) < p.noiseThreshold) continue;
      int y;
      if (p.mode == Placement.Mode.SURFACE) {
        y = surfaceY(w, x, z);
        if (y == Integer.MIN_VALUE) continue;
      } else {
        int lo = Math.max(p.minY, w.minY()), hi = Math.min(p.maxY, w.maxY() - 1);
        if (lo > hi) continue;
        y =
            p.distribution == Placement.Distribution.TRIANGLE
                ? (lo + hi) / 2 + (int) ((r.nextDouble() - r.nextDouble()) * (hi - lo) / 2.0)
                : lo + r.nextInt(hi - lo + 1);
      }
      switch (f.kind) {
        case ORE:
          ore(w, f, r, x, y, z);
          break;
        case TREE:
          tree(w, f, r, x, y, z);
          break;
        case PATCH:
          patch(w, f, r, x, y, z);
          break;
        case LAKE:
          lake(w, f, r, x, y, z);
          break;
        case SPRING:
          spring(w, f, x, y, z);
          break;
        default:
          break;
      }
    }
  }

  /**
   * Y of the first free block above the highest ground (ignoring leaves and logs), or {@link
   * Integer#MIN_VALUE} when the column is empty, under fluid or outside the writable area.
   */
  public static int surfaceY(BlockAccess w, int x, int z) {
    for (int y = w.maxY() - 1; y >= w.minY(); y--) {
      String b = w.get(x, y, z);
      if (b == null) return Integer.MIN_VALUE;
      if (isFree(b) || isFoliage(b)) continue;
      if (isFluid(b)) return Integer.MIN_VALUE;
      return y + 1;
    }
    return Integer.MIN_VALUE;
  }

  static boolean isFree(String b) {
    return b.equals(AIR) || b.equals("minecraft:cave_air") || b.equals("minecraft:void_air");
  }

  private static boolean isFoliage(String b) {
    return b.endsWith("_leaves") || b.endsWith("_log");
  }

  private static boolean isFluid(String b) {
    return b.startsWith("minecraft:water") || b.startsWith("minecraft:lava");
  }

  // ---- ore ----

  private void ore(BlockAccess w, FeatureDef f, Random r, int x, int y, int z) {
    SurfaceConfig sc = dim.worldGen.surface;
    String stone = BlockSpec.parse(sc.stoneBlock).toString();
    String deep = sc.deepBlock == null ? null : BlockSpec.parse(sc.deepBlock).toString();
    double radius = Math.max(1.0, Math.cbrt(f.size) * 0.9);
    double dx = r.nextGaussian() * 0.5, dy = r.nextGaussian() * 0.5, dz = r.nextGaussian() * 0.5;
    double cx = x, cy = y, cz = z;
    int placed = 0;
    int guard = f.size * 6;
    while (placed < f.size && guard-- > 0) {
      int bx = (int) Math.round(cx + r.nextGaussian() * radius * 0.6);
      int by = (int) Math.round(cy + r.nextGaussian() * radius * 0.6);
      int bz = (int) Math.round(cz + r.nextGaussian() * radius * 0.6);
      cx += dx;
      cy += dy;
      cz += dz;
      String cur = w.get(bx, by, bz);
      if (cur == null || !replaceable(f, cur, stone, deep)) continue;
      if (f.airExposureDiscard > 0
          && touchesAir(w, bx, by, bz)
          && r.nextDouble() < f.airExposureDiscard) continue;
      String block = f.block;
      if (f.deepBlock != null && deep != null && cur.equals(deep)) block = f.deepBlock;
      if (w.set(bx, by, bz, block)) placed++;
    }
  }

  private boolean replaceable(FeatureDef f, String cur, String stone, String deep) {
    if (!f.replaces.isEmpty()) {
      for (String s : f.replaces) if (BlockSpec.parse(s).toString().equals(cur)) return true;
      return false;
    }
    return cur.equals(stone) || (deep != null && cur.equals(deep));
  }

  private boolean touchesAir(BlockAccess w, int x, int y, int z) {
    int[][] n = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
    for (int[] d : n) {
      String b = w.get(x + d[0], y + d[1], z + d[2]);
      if (b != null && isFree(b)) return true;
    }
    return false;
  }

  // ---- tree ----

  private void tree(BlockAccess w, FeatureDef f, Random r, int x, int y, int z) {
    String ground = w.get(x, y - 1, z);
    String at = w.get(x, y, z);
    if (ground == null || at == null || !isFree(at) || isFree(ground) || isFluid(ground)) return;
    if (!f.ground.isEmpty()) {
      boolean ok = false;
      for (String g : f.ground) ok |= BlockSpec.parse(g).toString().equals(ground);
      if (!ok) return;
    } else if (!isSoilLike(ground)) return;
    int h =
        f.minHeight + (f.maxHeight > f.minHeight ? r.nextInt(f.maxHeight - f.minHeight + 1) : 0);
    int rad = f.foliageRadius;
    if (y + h + 2 >= w.maxY()) return;
    for (int i = 0; i < h; i++) {
      String b = w.get(x, y + i, z);
      if (b == null || !(isFree(b) || b.endsWith("_leaves") || b.endsWith("_sapling"))) return;
    }
    for (int dy = -2; dy <= 1; dy++) {
      int rr = dy >= 0 ? Math.max(0, rad - 1 - dy) : rad;
      for (int dx = -rr; dx <= rr; dx++)
        for (int dz = -rr; dz <= rr; dz++) {
          if (Math.abs(dx) == rr && Math.abs(dz) == rr && rr > 0 && (dy >= 0 || r.nextBoolean()))
            continue;
          int px = x + dx, py = y + h + dy, pz = z + dz;
          String cur = w.get(px, py, pz);
          if (cur != null && isFree(cur)) w.set(px, py, pz, f.leavesBlock);
        }
    }
    for (int i = 0; i < h; i++) w.set(x, y + i, z, f.trunkBlock);
  }

  private static boolean isSoilLike(String b) {
    return b.equals("minecraft:grass_block")
        || b.equals("minecraft:dirt")
        || b.equals("minecraft:podzol")
        || b.equals("minecraft:coarse_dirt")
        || b.equals("minecraft:rooted_dirt")
        || b.equals("minecraft:moss_block")
        || b.equals("minecraft:mycelium");
  }

  // ---- patch ----

  private void patch(BlockAccess w, FeatureDef f, Random r, int x, int y, int z) {
    for (int i = 0; i < f.size; i++) {
      int px = x + r.nextInt(f.spread * 2 + 1) - f.spread;
      int pz = z + r.nextInt(f.spread * 2 + 1) - f.spread;
      int py = surfaceY(w, px, pz);
      if (py == Integer.MIN_VALUE) continue;
      String below = w.get(px, py - 1, pz);
      String at = w.get(px, py, pz);
      if (below == null || at == null || !isFree(at) || isFree(below) || isFluid(below)) continue;
      if (below.endsWith("_leaves") || below.endsWith("_log")) continue;
      w.set(px, py, pz, f.block);
    }
  }

  // ---- lake and spring ----

  private void lake(BlockAccess w, FeatureDef f, Random r, int x, int y, int z) {
    int seaLevel = dim.worldGen.fluids.seaLevel;
    if (y < seaLevel) return;
    int rx = 3 + r.nextInt(3), rz = 3 + r.nextInt(3), depth = 3;
    // The fluid fills up to the lowest rim so it cannot spill. Check the rim first.
    for (int dx = -rx; dx <= rx; dx++)
      for (int dz = -rz; dz <= rz; dz++) {
        double e = (dx * dx) / (double) (rx * rx) + (dz * dz) / (double) (rz * rz);
        if (e > 1.0) continue;
        String b = w.get(x + dx, y - 1, z + dz);
        if (b == null) return;
        if (isFluid(b)) return;
      }
    for (int dx = -rx; dx <= rx; dx++)
      for (int dz = -rz; dz <= rz; dz++) {
        double e = (dx * dx) / (double) (rx * rx) + (dz * dz) / (double) (rz * rz);
        if (e > 1.0) continue;
        int d = (int) Math.round(depth * (1 - e));
        for (int dy = 0; dy < d; dy++)
          w.set(x + dx, y - 1 - dy, z + dz, dy == 0 ? f.block : f.block);
        // Clear what stood above the pool.
        for (int dy = 0; dy < 4; dy++) {
          String b = w.get(x + dx, y + dy, z + dz);
          if (b != null && !isFree(b) && !b.endsWith("_leaves") && !b.endsWith("_log"))
            w.set(x + dx, y + dy, z + dz, AIR);
        }
      }
  }

  private void spring(BlockAccess w, FeatureDef f, int x, int y, int z) {
    SurfaceConfig sc = dim.worldGen.surface;
    String stone = BlockSpec.parse(sc.stoneBlock).toString();
    String deep = sc.deepBlock == null ? null : BlockSpec.parse(sc.deepBlock).toString();
    String here = w.get(x, y, z);
    if (here == null || !(here.equals(stone) || here.equals(deep))) return;
    String up = w.get(x, y + 1, z), down = w.get(x, y - 1, z);
    if (up == null || down == null || !(up.equals(stone) || up.equals(deep))) return;
    if (!(down.equals(stone) || down.equals(deep))) return;
    int air = 0, rock = 0;
    int[][] n = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    for (int[] d : n) {
      String b = w.get(x + d[0], y, z + d[1]);
      if (b == null) return;
      if (isFree(b)) air++;
      else if (b.equals(stone) || b.equals(deep)) rock++;
    }
    if (air == 1 && rock == 3) w.set(x, y, z, f.block);
  }
}
