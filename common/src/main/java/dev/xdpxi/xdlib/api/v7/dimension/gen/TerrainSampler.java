package dev.xdpxi.xdlib.api.v7.dimension.gen;

import dev.xdpxi.xdlib.api.v7.dimension.Dimension;
import dev.xdpxi.xdlib.api.v7.dimension.worldgen.*;
import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Generates terrain for native chunk generators. Produces blocks for one chunk at a time and holds
 * no mutable state per chunk, so it is safe to call from several generation threads at once.
 */
public final class TerrainSampler implements Density.Context {
  private static final int CELL_XZ = 4;
  private static final int CELL_Y = 8;

  private final Dimension dim;
  private final Terrain terrain;
  private final Density fin;
  private final long seed;
  private final Map<NoiseLayer, LayerNoise> noises = new IdentityHashMap<>();
  private final BiomeSelector biomes;
  private final LayerNoise[] ruleNoise;
  private final int minY;
  private final int maxY;
  private final int seaLevel;
  private final String seaFluid;
  private final boolean hasBiomeOffset;

  public TerrainSampler(Dimension dim, long worldSeed) {
    this.dim = dim;
    this.seed = dim.worldGen.seed != null ? dim.worldGen.seed : worldSeed;
    this.terrain = Terrain.of(dim);
    this.fin = terrain.carved;
    for (NoiseLayer l : terrain.layers) noises.put(l, new LayerNoise(l, layerScale(l), this.seed));
    this.biomes = new BiomeSelector(dim.worldGen.biomes, this.seed);
    this.minY = dim.type.minY;
    this.maxY = dim.type.minY + dim.type.height;
    this.seaLevel = dim.worldGen.fluids.seaLevel;
    this.seaFluid = dim.worldGen.fluids.seaFluid;
    boolean off = false;
    for (BiomeDef b : dim.worldGen.biomes.biomes) off |= b.heightOffset != 0;
    hasBiomeOffset = off && dim.worldGen.noise.shape == TerrainShape.SURFACE;
    // Surface rule noises.
    int count = 0;
    for (SurfaceRule r : allRules()) if (r.useNoise) count++;
    ruleNoise = new LayerNoise[count];
    int i = 0;
    for (SurfaceRule r : allRules())
      if (r.useNoise) {
        NoiseLayer l = ruleLayer(r, i);
        ruleNoise[i++] = new LayerNoise(l, 1.0, this.seed);
      }
  }

  private double layerScale(NoiseLayer l) {
    return l == terrain.caveLayer ? 1.0 : dim.worldGen.noise.scale;
  }

  static NoiseLayer ruleLayer(SurfaceRule r, int index) {
    NoiseLayer l = new NoiseLayer();
    l.frequency = r.noiseFrequency;
    l.octaves = 2;
    l.seedOffset = 5000 + index;
    return l;
  }

  private java.util.List<SurfaceRule> allRules() {
    java.util.List<SurfaceRule> out = new java.util.ArrayList<>(dim.worldGen.surface.rules);
    for (BiomeDef b : dim.worldGen.biomes.biomes)
      if (b.surface != null) out.addAll(b.surface.rules);
    return out;
  }

  @Override
  public LayerNoise noise(NoiseLayer layer) {
    LayerNoise n = noises.get(layer);
    if (n == null) throw new IllegalStateException("Unknown noise layer");
    return n;
  }

  public Terrain terrain() {
    return terrain;
  }

  public BiomeSelector biomes() {
    return biomes;
  }

  public BiomeDef biomeAt(int x, int z) {
    return biomes.pick(x, z);
  }

  /** Density at a position, without interpolation. Positive is solid. */
  public double density(double x, double y, double z) {
    double d = fin.eval(this, x, y, z);
    if (hasBiomeOffset) d += biomes.pick(x, z).heightOffset / terrain.smoothing;
    return d;
  }

  /**
   * Fills one chunk. {@code chunkX} and {@code chunkZ} are chunk coordinates. The sink receives
   * chunk local x and z.
   */
  public void fillChunk(int chunkX, int chunkZ, BlockSink sink) {
    final int h = maxY - minY;
    final int cellsY = (h + CELL_Y - 1) / CELL_Y;
    final int cellsX = 16 / CELL_XZ;
    final int gx = cellsX + 1, gy = cellsY + 1;
    double[][][] grid = new double[gx][gy][gx];
    int bx = chunkX << 4, bz = chunkZ << 4;
    for (int i = 0; i < gx; i++)
      for (int k = 0; k < gx; k++)
        for (int j = 0; j < gy; j++)
          grid[i][j][k] = density(bx + i * CELL_XZ, minY + j * CELL_Y, bz + k * CELL_XZ);

    boolean[] solid = new boolean[h];
    for (int lx = 0; lx < 16; lx++) {
      for (int lz = 0; lz < 16; lz++) {
        int wx = bx + lx, wz = bz + lz;
        int ci = lx / CELL_XZ, ck = lz / CELL_XZ;
        double fx = (lx % CELL_XZ) / (double) CELL_XZ, fz = (lz % CELL_XZ) / (double) CELL_XZ;
        for (int yy = 0; yy < h; yy++) {
          int cj = yy / CELL_Y;
          double fy = (yy % CELL_Y) / (double) CELL_Y;
          double d =
              lerp3(
                  fx,
                  fy,
                  fz,
                  grid[ci][cj][ck],
                  grid[ci + 1][cj][ck],
                  grid[ci][cj + 1][ck],
                  grid[ci + 1][cj + 1][ck],
                  grid[ci][cj][ck + 1],
                  grid[ci + 1][cj][ck + 1],
                  grid[ci][cj + 1][ck + 1],
                  grid[ci + 1][cj + 1][ck + 1]);
          solid[yy] = d > 0;
        }
        column(wx, wz, lx, lz, solid, sink);
      }
    }
  }

  private static double lerp3(
      double fx,
      double fy,
      double fz,
      double c000,
      double c100,
      double c010,
      double c110,
      double c001,
      double c101,
      double c011,
      double c111) {
    double x00 = c000 + (c100 - c000) * fx;
    double x10 = c010 + (c110 - c010) * fx;
    double x01 = c001 + (c101 - c001) * fx;
    double x11 = c011 + (c111 - c011) * fx;
    double y0 = x00 + (x10 - x00) * fy;
    double y1 = x01 + (x11 - x01) * fy;
    return y0 + (y1 - y0) * fz;
  }

  private void column(int wx, int wz, int lx, int lz, boolean[] solid, BlockSink sink) {
    WorldGen g = dim.worldGen;
    SurfaceConfig sc = g.surface;
    BiomeDef biome = biomes.pick(wx, wz);
    SurfaceConfig bs = biome.surface;
    String top = bs != null ? bs.topBlock : sc.topBlock;
    String filler = bs != null ? bs.fillerBlock : sc.fillerBlock;
    FluidConfig fc = g.fluids;
    final int h = solid.length;
    int run = 0; // solid blocks above, counting down from the highest
    for (int yy = h - 1; yy >= 0; yy--) {
      int y = minY + yy;
      if (!solid[yy]) {
        run = 0;
        if (y < seaLevel) {
          sink.set(lx, y, lz, seaFluid);
        } else if (y <= fc.deepFluidLevel && y > minY + sc.bedrockThickness) {
          sink.set(lx, y, lz, fc.deepFluid);
        }
        continue;
      }
      run++;
      sink.set(lx, y, lz, blockFor(sc, bs, top, filler, wx, y, wz, yy, solid, biome));
    }
  }

  /** Chooses the block of a solid voxel. */
  private String blockFor(
      SurfaceConfig sc,
      SurfaceConfig bs,
      String top,
      String filler,
      int wx,
      int y,
      int wz,
      int yy,
      boolean[] solid,
      BiomeDef biome) {
    final int h = solid.length;
    // Bedrock.
    if (sc.bedrockFloor && y < minY + sc.bedrockThickness) {
      int above = y - minY;
      if (above == 0 || hash(wx, y, wz) % sc.bedrockThickness >= above) return Blocks.BEDROCK;
    }
    if (sc.bedrockCeiling && y >= maxY - sc.bedrockThickness) {
      int below = maxY - 1 - y;
      if (below == 0 || hash(wx, y, wz) % sc.bedrockThickness >= below) return Blocks.BEDROCK;
    }
    // Depth below the surface: solid blocks directly above this one.
    int above = 0;
    for (int k = yy + 1; k < h && solid[k]; k++) above++;
    int depthFromTop = above + 1; // 1 means top block
    // Is the column top under fluid?
    boolean underwater = false;
    if (depthFromTop <= sc.depth) {
      int topY = y + above;
      underwater = topY + 1 < seaLevel;
    }
    // Rules: dimension rules, then biome rules.
    int ri = 0;
    for (SurfaceRule r : sc.rules) {
      String b = applyRule(r, ri, y, depthFromTop, underwater, biome, wx, wz, sc);
      if (r.useNoise) ri++;
      if (b != null) return b;
    }
    if (bs != null) {
      for (SurfaceRule r : bs.rules) {
        String b = applyRule(r, ri, y, depthFromTop, underwater, biome, wx, wz, sc);
        if (r.useNoise) ri++;
        if (b != null) return b;
      }
    }
    if (depthFromTop == 1) {
      if (underwater && sc.underwaterBlock != null) return sc.underwaterBlock;
      return top;
    }
    if (depthFromTop <= sc.depth) return filler;
    if (sc.deepBlock != null && y < sc.deepslateY) return sc.deepBlock;
    return sc.stoneBlock;
  }

  private String applyRule(
      SurfaceRule r,
      int noiseIndex,
      int y,
      int depthFromTop,
      boolean underwater,
      BiomeDef biome,
      int wx,
      int wz,
      SurfaceConfig sc) {
    if (r.surfaceOnly ? depthFromTop != 1 : depthFromTop > sc.depth) return null;
    if (r.minY != null && y < r.minY) return null;
    if (r.maxY != null && y > r.maxY) return null;
    if (!r.biomes.isEmpty() && !r.biomes.contains(biome.id)) return null;
    if (r.underwater != null && r.underwater != underwater) return null;
    if (r.useNoise) {
      if (noiseIndex >= ruleNoise.length) return null;
      double v = ruleNoise[noiseIndex].sample(wx, 0, wz);
      if (v < r.noiseMin || v > r.noiseMax) return null;
    }
    return r.block;
  }

  private int hash(int x, int y, int z) {
    long h = seed ^ (x * 341873128712L) ^ (y * 132897987541L) ^ (z * 42317861L);
    h = (h ^ (h >>> 33)) * 0xff51afd7ed558ccdL;
    h = (h ^ (h >>> 33)) * 0xc4ceb9fe1a85ec53L;
    h ^= h >>> 33;
    return (int) ((h >>> 1) & 0x7fffffff);
  }

  /** Top solid y of a column, found by density search. Returns {@code minY - 1} when empty. */
  public int surfaceY(int x, int z) {
    for (int y = maxY - 1; y >= minY; y--) {
      if (density(x, y, z) > 0) return y;
    }
    return minY - 1;
  }
}
