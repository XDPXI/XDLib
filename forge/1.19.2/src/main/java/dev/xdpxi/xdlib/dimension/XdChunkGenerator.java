package dev.xdpxi.xdlib.dimension;

import static dev.xdpxi.xdlib.Common.log;

import com.mojang.serialization.Codec;
import dev.xdpxi.xdlib.api.v7.dimension.gen.BlockAccess;
import dev.xdpxi.xdlib.api.v7.dimension.gen.NativeWorld;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.structure.StructureSet;

/**
 * Chunk generator of an XDLib dimension on Forge 1.19.2. Terrain and features come from {@link
 * NativeWorld}, the same engine the Bukkit backend uses. The generator is never written to
 * level.dat (the dimension is not part of the world generation settings), so its codec is a
 * placeholder.
 */
final class XdChunkGenerator extends ChunkGenerator {
  private final NativeWorld world;
  private final Map<String, BlockState> states = new ConcurrentHashMap<>();
  private final Registry<net.minecraft.world.level.block.Block> blocks;

  XdChunkGenerator(Registry<StructureSet> structureSets, XdBiomeSource biomes, NativeWorld world) {
    super(
        structureSets,
        Optional.of(HolderSet.direct()),
        biomes,
        holder -> BiomeGenerationSettings.EMPTY);
    this.world = world;
    this.blocks = Registry.BLOCK;
  }

  NativeWorld world() {
    return world;
  }

  /** Parses a block id with optional state. Unknown ids become air and are logged once. */
  BlockState state(String id) {
    return states.computeIfAbsent(
        id,
        key -> {
          try {
            return BlockStateParser.parseForBlock(blocks, key, false).blockState();
          } catch (Exception e) {
            log.warn(
                "[Dimensions] Unknown block '{}' in {}, using air.", key, world.dimension().id);
            return Blocks.AIR.defaultBlockState();
          }
        });
  }

  @Override
  protected Codec<? extends ChunkGenerator> codec() {
    return Codec.unit(() -> this);
  }

  @Override
  public void applyCarvers(
      WorldGenRegion region,
      long seed,
      RandomState random,
      BiomeManager biomes,
      StructureManager structures,
      ChunkAccess chunk,
      GenerationStep.Carving step) {}

  @Override
  public void buildSurface(
      WorldGenRegion region, StructureManager structures, RandomState random, ChunkAccess chunk) {}

  @Override
  public void spawnOriginalMobs(WorldGenRegion region) {}

  @Override
  public CompletableFuture<ChunkAccess> fillFromNoise(
      Executor executor,
      Blender blender,
      RandomState random,
      StructureManager structures,
      ChunkAccess chunk) {
    return CompletableFuture.supplyAsync(
        () -> {
          Heightmap oceanFloor = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG);
          Heightmap surface = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG);
          BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
          world
              .sampler()
              .fillChunk(
                  chunk.getPos().x,
                  chunk.getPos().z,
                  (x, y, z, block) -> {
                    BlockState s = state(block);
                    if (s.isAir()) return;
                    chunk.setBlockState(pos.set(x, y, z), s, false);
                    oceanFloor.update(x, y, z, s);
                    surface.update(x, y, z, s);
                  });
          return chunk;
        },
        executor);
  }

  @Override
  public void applyBiomeDecoration(
      WorldGenLevel level, ChunkAccess chunk, StructureManager structures) {
    if (!(level instanceof WorldGenRegion)) return;
    world
        .features()
        .populate(new RegionAccess((WorldGenRegion) level), chunk.getPos().x, chunk.getPos().z);
  }

  @Override
  public int getGenDepth() {
    return world.dimension().type.height;
  }

  @Override
  public int getSeaLevel() {
    return world.dimension().worldGen.fluids.seaLevel;
  }

  @Override
  public int getMinY() {
    return world.dimension().type.minY;
  }

  @Override
  public int getBaseHeight(
      int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState random) {
    int y = world.sampler().surfaceY(x, z);
    int top = level.getMinBuildHeight() + level.getHeight();
    switch (type) {
      case OCEAN_FLOOR:
      case OCEAN_FLOOR_WG:
        return Math.min(top, y + 1);
      default:
        return Math.min(top, Math.max(y + 1, getSeaLevel()));
    }
  }

  @Override
  public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState random) {
    int min = level.getMinBuildHeight();
    BlockState[] col = new BlockState[level.getHeight()];
    int surface = world.sampler().surfaceY(x, z);
    BlockState stone = state(world.dimension().worldGen.surface.stoneBlock);
    for (int i = 0; i < col.length; i++)
      col[i] = min + i <= surface ? stone : Blocks.AIR.defaultBlockState();
    return new NoiseColumn(min, col);
  }

  @Override
  public void addDebugScreenInfo(List<String> info, RandomState random, BlockPos pos) {}

  /** Reads and writes blocks of the generation region, never outside the area it allows. */
  private final class RegionAccess implements BlockAccess {
    private final WorldGenRegion region;
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

    RegionAccess(WorldGenRegion region) {
      this.region = region;
    }

    private boolean inside(int x, int y, int z) {
      if (y < minY() || y >= maxY()) return false;
      int cx = (x >> 4), cz = (z >> 4);
      int dx = Math.abs(cx - region.getCenter().x), dz = Math.abs(cz - region.getCenter().z);
      return dx <= 1 && dz <= 1;
    }

    @Override
    public String get(int x, int y, int z) {
      if (!inside(x, y, z)) return null;
      ResourceLocation key =
          Registry.BLOCK.getKey(region.getBlockState(pos.set(x, y, z)).getBlock());
      return key.toString();
    }

    @Override
    public boolean set(int x, int y, int z, String block) {
      if (!inside(x, y, z)) return false;
      return region.setBlock(pos.set(x, y, z), state(block), 2);
    }

    @Override
    public int minY() {
      return world.minY();
    }

    @Override
    public int maxY() {
      return world.maxY();
    }
  }
}
