package dev.xdpxi.xdlib.dimension;

import static dev.xdpxi.xdlib.Common.log;

import com.mojang.brigadier.StringReader;
import com.mojang.serialization.Codec;
import dev.xdpxi.xdlib.api.v7.dimension.gen.BlockAccess;
import dev.xdpxi.xdlib.api.v7.dimension.gen.BlockSink;
import dev.xdpxi.xdlib.api.v7.dimension.gen.NativeWorld;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.command.arguments.BlockStateParser;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.registry.Registry;
import net.minecraft.world.Blockreader;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.IWorld;
import net.minecraft.world.chunk.IChunk;
import net.minecraft.world.gen.ChunkGenerator;
import net.minecraft.world.gen.Heightmap;
import net.minecraft.world.gen.WorldGenRegion;
import net.minecraft.world.gen.feature.structure.StructureManager;
import net.minecraft.world.gen.settings.DimensionStructuresSettings;

/**
 * Chunk generator of an XDLib dimension on Forge 1.16.5. Terrain and features come from {@link
 * NativeWorld}, the same engine the other backends use. It is never written to level.dat (the
 * dimension is not part of the world generation settings), so its codec is a placeholder.
 */
final class XdChunkGenerator extends ChunkGenerator {
  private final NativeWorld world;
  private final Map<String, BlockState> states = new ConcurrentHashMap<String, BlockState>();

  XdChunkGenerator(XdBiomeSource biomes, NativeWorld world) {
    super(
        biomes,
        new DimensionStructuresSettings(
            Optional.empty(),
            Collections.<net.minecraft.world.gen.feature.structure.Structure<?>,
                net.minecraft.world.gen.settings.StructureSeparationSettings>emptyMap()));
    this.world = world;
  }

  NativeWorld world() {
    return world;
  }

  /** Parses a block id with optional state. Unknown ids become air and are logged once. */
  BlockState state(String id) {
    BlockState s = states.get(id);
    if (s != null) return s;
    try {
      s = new BlockStateParser(new StringReader(id), false).parse(false).getState();
    } catch (Exception e) {
      s = null;
    }
    if (s == null) {
      // Blocks added after 1.16.5 (amethyst, copper, deepslate) do not exist here.
      String fallback = "minecraft:air".equals(id) ? id : "minecraft:stone";
      log.warn("[Dimensions] Block '{}' does not exist in Minecraft 1.16.5 ({}). Using {}.", id, world.dimension().id, fallback);
      s = "minecraft:air".equals(id) ? Blocks.AIR.defaultBlockState() : Blocks.STONE.defaultBlockState();
    }
    states.put(id, s);
    return s;
  }

  @Override
  protected Codec<? extends ChunkGenerator> codec() {
    final ChunkGenerator self = this;
    return Codec.unit(() -> self);
  }

  @Override
  public ChunkGenerator withSeed(long seed) {
    return this;
  }

  @Override
  public void buildSurfaceAndBedrock(WorldGenRegion region, IChunk chunk) {}

  @Override
  public void fillFromNoise(IWorld level, net.minecraft.world.gen.feature.structure.StructureManager structures, final IChunk chunk) {
    final Heightmap oceanFloor = chunk.getOrCreateHeightmapUnprimed(Heightmap.Type.OCEAN_FLOOR_WG);
    final Heightmap surface = chunk.getOrCreateHeightmapUnprimed(Heightmap.Type.WORLD_SURFACE_WG);
    final BlockPos.Mutable pos = new BlockPos.Mutable();
    world
        .sampler()
        .fillChunk(
            chunk.getPos().x,
            chunk.getPos().z,
            new BlockSink() {
              @Override
              public void set(int x, int y, int z, String block) {
                BlockState s = state(block);
                if (s.isAir()) return;
                chunk.setBlockState(pos.set(x, y, z), s, false);
                oceanFloor.update(x, y, z, s);
                surface.update(x, y, z, s);
              }
            });
  }

  @Override
  public void applyBiomeDecoration(WorldGenRegion region, StructureManager structures) {
    world
        .features()
        .populate(new RegionAccess(region), region.getCenterX(), region.getCenterZ());
  }

  @Override
  public int getSpawnHeight() {
    return Math.max(world.minY() + 1, world.findSpawn()[1]);
  }

  @Override
  public int getSeaLevel() {
    return world.dimension().worldGen.fluids.seaLevel;
  }

  @Override
  public int getBaseHeight(int x, int z, Heightmap.Type type) {
    int y = world.sampler().surfaceY(x, z);
    switch (type) {
      case OCEAN_FLOOR:
      case OCEAN_FLOOR_WG:
        return Math.min(world.maxY(), y + 1);
      default:
        return Math.min(world.maxY(), Math.max(y + 1, getSeaLevel()));
    }
  }

  @Override
  public IBlockReader getBaseColumn(int x, int z) {
    BlockState[] col = new BlockState[world.maxY() - world.minY()];
    int surface = world.sampler().surfaceY(x, z);
    BlockState stone = state(world.dimension().worldGen.surface.stoneBlock);
    for (int i = 0; i < col.length; i++)
      col[i] = world.minY() + i <= surface ? stone : Blocks.AIR.defaultBlockState();
    return new Blockreader(col);
  }

  /** Reads and writes blocks of the generation region, never outside the area it allows. */
  private final class RegionAccess implements BlockAccess {
    private final WorldGenRegion region;
    private final BlockPos.Mutable pos = new BlockPos.Mutable();

    RegionAccess(WorldGenRegion region) {
      this.region = region;
    }

    private boolean inside(int x, int y, int z) {
      if (y < minY() || y >= maxY()) return false;
      int dx = Math.abs((x >> 4) - region.getCenterX());
      int dz = Math.abs((z >> 4) - region.getCenterZ());
      return dx <= 1 && dz <= 1;
    }

    @Override
    public String get(int x, int y, int z) {
      if (!inside(x, y, z)) return null;
      return Registry.BLOCK.getKey(region.getBlockState(pos.set(x, y, z)).getBlock()).toString();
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
