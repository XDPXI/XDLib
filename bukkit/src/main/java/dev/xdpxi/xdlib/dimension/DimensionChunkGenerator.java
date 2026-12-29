package dev.xdpxi.xdlib.dimension;

import dev.xdpxi.xdlib.api.v7.dimension.Dimension;
import dev.xdpxi.xdlib.api.v7.dimension.gen.TerrainSampler;
import dev.xdpxi.xdlib.api.v7.dimension.worldgen.FluidConfig;
import java.util.List;
import java.util.Random;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.WorldInfo;

/**
 * Chunk generator for a dimension. Fills terrain, surface, bedrock, caves and fluids from the
 * dimension's noise configuration. Safe to call from several generation threads.
 */
final class DimensionChunkGenerator extends ChunkGenerator {
  private final SamplerHolder holder;
  private final BlockCache blocks;
  private final List<BlockPopulator> populators;

  DimensionChunkGenerator(
      SamplerHolder holder, BlockCache blocks, List<BlockPopulator> populators) {
    this.holder = holder;
    this.blocks = blocks;
    this.populators = populators;
  }

  @Override
  public void generateNoise(WorldInfo info, Random random, int chunkX, int chunkZ, ChunkData data) {
    TerrainSampler s = holder.sampler(info.getSeed());
    s.fillChunk(chunkX, chunkZ, (x, y, z, block) -> data.setBlock(x, y, z, blocks.get(block)));
  }

  @Override
  public List<BlockPopulator> getDefaultPopulators(World world) {
    return populators;
  }

  @Override
  public boolean shouldGenerateNoise() {
    return false;
  }

  @Override
  public boolean shouldGenerateSurface() {
    return false;
  }

  @Override
  public boolean shouldGenerateBedrock() {
    return false;
  }

  @Override
  public boolean shouldGenerateCaves() {
    return false;
  }

  @Override
  public boolean shouldGenerateDecorations() {
    return holder.dimension().worldGen.features.vanillaDecorations;
  }

  @Override
  public boolean shouldGenerateMobs() {
    return true;
  }

  @Override
  public boolean shouldGenerateStructures() {
    return holder.dimension().worldGen.structures.vanillaEnabled;
  }

  /** Finds dry land near the origin for the world spawn. */
  @Override
  public Location getFixedSpawnLocation(World world, Random random) {
    TerrainSampler s = holder.sampler(world.getSeed());
    Dimension d = holder.dimension();
    FluidConfig fc = d.worldGen.fluids;
    int step = 16;
    for (int r = 0; r <= 24; r++) {
      for (int dx = -r; dx <= r; dx++) {
        for (int dz = -r; dz <= r; dz++) {
          if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
          int x = dx * step, z = dz * step;
          int y = s.surfaceY(x, z);
          if (y >= d.type.minY && y + 1 >= fc.seaLevel)
            return new Location(world, x + 0.5, y + 1, z + 0.5);
        }
      }
    }
    return null; // Let the server pick.
  }

  @Override
  public int getBaseHeight(
      WorldInfo info, Random random, int x, int z, org.bukkit.HeightMap heightMap) {
    TerrainSampler s = holder.sampler(info.getSeed());
    int y = s.surfaceY(x, z);
    Dimension d = holder.dimension();
    int sea = d.worldGen.fluids.seaLevel;
    switch (heightMap) {
      case OCEAN_FLOOR:
      case OCEAN_FLOOR_WG:
        return y + 1;
      default:
        return Math.max(y + 1, Math.min(sea, d.type.minY + d.type.height));
    }
  }
}
