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
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.command.argument.BlockArgumentParser;
import net.minecraft.structure.StructureSet;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.registry.Registry;
import net.minecraft.util.registry.RegistryEntryList;
import net.minecraft.world.ChunkRegion;
import net.minecraft.world.HeightLimitView;
import net.minecraft.world.Heightmap;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.biome.GenerationSettings;
import net.minecraft.world.biome.source.BiomeAccess;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.gen.GenerationStep;
import net.minecraft.world.gen.StructureAccessor;
import net.minecraft.world.gen.chunk.Blender;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.minecraft.world.gen.chunk.VerticalBlockSample;
import net.minecraft.world.gen.noise.NoiseConfig;

/**
 * Chunk generator of an XDLib dimension on Fabric 1.19.2. Terrain and features come from {@link
 * NativeWorld}, the same engine the Bukkit and Forge backends use. It is never written to
 * level.dat, so its codec is a placeholder.
 */
final class FabricChunkGenerator extends ChunkGenerator {
  private final NativeWorld world;
  private final Map<String, BlockState> states = new ConcurrentHashMap<>();

  FabricChunkGenerator(
      Registry<StructureSet> structureSets, FabricBiomeSource biomes, NativeWorld world) {
    super(
        structureSets,
        Optional.of(RegistryEntryList.of()),
        biomes,
        entry -> GenerationSettings.INSTANCE);
    this.world = world;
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
            return BlockArgumentParser.block(Registry.BLOCK, key, false).blockState();
          } catch (Exception e) {
            log.warn(
                "[Dimensions] Unknown block '{}' in {}, using air.", key, world.dimension().id);
            return Blocks.AIR.getDefaultState();
          }
        });
  }

  @Override
  protected Codec<? extends ChunkGenerator> getCodec() {
    return Codec.unit(() -> this);
  }

  @Override
  public void carve(
      ChunkRegion region,
      long seed,
      NoiseConfig noise,
      BiomeAccess biomes,
      StructureAccessor structures,
      Chunk chunk,
      GenerationStep.Carver carver) {}

  @Override
  public void buildSurface(
      ChunkRegion region, StructureAccessor structures, NoiseConfig noise, Chunk chunk) {}

  @Override
  public void populateEntities(ChunkRegion region) {}

  @Override
  public CompletableFuture<Chunk> populateNoise(
      Executor executor,
      Blender blender,
      NoiseConfig noise,
      StructureAccessor structures,
      Chunk chunk) {
    return CompletableFuture.supplyAsync(
        () -> {
          Heightmap oceanFloor = chunk.getHeightmap(Heightmap.Type.OCEAN_FLOOR_WG);
          Heightmap surface = chunk.getHeightmap(Heightmap.Type.WORLD_SURFACE_WG);
          BlockPos.Mutable pos = new BlockPos.Mutable();
          world
              .sampler()
              .fillChunk(
                  chunk.getPos().x,
                  chunk.getPos().z,
                  (x, y, z, block) -> {
                    BlockState s = state(block);
                    if (s.isAir()) return;
                    chunk.setBlockState(pos.set(x, y, z), s, false);
                    oceanFloor.trackUpdate(x, y, z, s);
                    surface.trackUpdate(x, y, z, s);
                  });
          return chunk;
        },
        executor);
  }

  @Override
  public void generateFeatures(
      StructureWorldAccess level, Chunk chunk, StructureAccessor structures) {
    if (!(level instanceof ChunkRegion)) return;
    world
        .features()
        .populate(new RegionAccess((ChunkRegion) level), chunk.getPos().x, chunk.getPos().z);
  }

  @Override
  public int getWorldHeight() {
    return world.dimension().type.height;
  }

  @Override
  public int getSeaLevel() {
    return world.dimension().worldGen.fluids.seaLevel;
  }

  @Override
  public int getMinimumY() {
    return world.dimension().type.minY;
  }

  @Override
  public int getHeight(
      int x, int z, Heightmap.Type type, HeightLimitView level, NoiseConfig noise) {
    int y = world.sampler().surfaceY(x, z);
    int top = level.getBottomY() + level.getHeight();
    switch (type) {
      case OCEAN_FLOOR:
      case OCEAN_FLOOR_WG:
        return Math.min(top, y + 1);
      default:
        return Math.min(top, Math.max(y + 1, getSeaLevel()));
    }
  }

  @Override
  public VerticalBlockSample getColumnSample(
      int x, int z, HeightLimitView level, NoiseConfig noise) {
    int min = level.getBottomY();
    BlockState[] col = new BlockState[level.getHeight()];
    int surface = world.sampler().surfaceY(x, z);
    BlockState stone = state(world.dimension().worldGen.surface.stoneBlock);
    for (int i = 0; i < col.length; i++)
      col[i] = min + i <= surface ? stone : Blocks.AIR.getDefaultState();
    return new VerticalBlockSample(min, col);
  }

  @Override
  public void getDebugHudText(List<String> text, NoiseConfig noise, BlockPos pos) {}

  /** Reads and writes blocks of the generation region, never outside the area it allows. */
  private final class RegionAccess implements BlockAccess {
    private final ChunkRegion region;
    private final BlockPos.Mutable pos = new BlockPos.Mutable();

    RegionAccess(ChunkRegion region) {
      this.region = region;
    }

    private boolean inside(int x, int y, int z) {
      if (y < minY() || y >= maxY()) return false;
      int dx = Math.abs((x >> 4) - region.getCenterPos().x);
      int dz = Math.abs((z >> 4) - region.getCenterPos().z);
      return dx <= 1 && dz <= 1;
    }

    @Override
    public String get(int x, int y, int z) {
      if (!inside(x, y, z)) return null;
      Block b = region.getBlockState(pos.set(x, y, z)).getBlock();
      return Registry.BLOCK.getId(b).toString();
    }

    @Override
    public boolean set(int x, int y, int z, String block) {
      if (!inside(x, y, z)) return false;
      return region.setBlockState(pos.set(x, y, z), state(block), 2);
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
