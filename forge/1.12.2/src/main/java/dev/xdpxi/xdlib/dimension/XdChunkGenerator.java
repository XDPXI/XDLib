package dev.xdpxi.xdlib.dimension;

import static dev.xdpxi.xdlib.Common.log;

import dev.xdpxi.xdlib.api.v7.dimension.gen.BlockAccess;
import dev.xdpxi.xdlib.api.v7.dimension.gen.BlockSink;
import dev.xdpxi.xdlib.api.v7.dimension.gen.NativeWorld;
import dev.xdpxi.xdlib.legacy.LegacyBlocks;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.init.Blocks;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkPrimer;
import net.minecraft.world.gen.IChunkGenerator;

/**
 * Chunk generator of an XDLib dimension on Forge 1.12.2. Terrain and features come from {@link
 * NativeWorld}, the same engine the other backends use.
 */
final class XdChunkGenerator implements IChunkGenerator {
  private final World world;
  private final NativeWorld nw;
  private final Map<String, IBlockState> states = new ConcurrentHashMap<String, IBlockState>();

  XdChunkGenerator(World world, NativeWorld nw) {
    this.world = world;
    this.nw = nw;
  }

  /**
   * Translates a modern block id to a 1.12.2 block state. Unknown blocks become stone, once logged.
   */
  IBlockState state(String id) {
    IBlockState s = states.get(id);
    if (s != null) return s;
    LegacyBlocks.Entry e = LegacyBlocks.resolve(id, false);
    Block b = Block.REGISTRY.getObject(new ResourceLocation("minecraft", e.name));
    if (b == null || (b == Blocks.AIR && !e.name.equals("air"))) {
      log.warn(
          "[Dimensions] Block '{}' has no equivalent in Minecraft 1.12.2 ({}). Using stone.",
          id,
          nw.dimension().id);
      b = Blocks.STONE;
      s = b.getDefaultState();
    } else {
      if (e.approximate)
        log.debug(
            "[Dimensions] Block '{}' is approximated by {}:{} on 1.12.2.", id, e.name, e.meta);
      try {
        s = b.getStateFromMeta(e.meta);
      } catch (RuntimeException ex) {
        s = b.getDefaultState();
      }
    }
    states.put(id, s);
    return s;
  }

  @Override
  public Chunk generateChunk(final int x, final int z) {
    final ChunkPrimer primer = new ChunkPrimer();
    nw.sampler()
        .fillChunk(
            x,
            z,
            new BlockSink() {
              @Override
              public void set(int lx, int y, int lz, String block) {
                if (y < 0 || y > 255) return;
                IBlockState s = state(block);
                if (s.getBlock() == Blocks.AIR) return;
                primer.setBlockState(lx, y, lz, s);
              }
            });
    Chunk chunk = new Chunk(world, primer, x, z);
    byte[] biomes = chunk.getBiomeArray();
    Biome[] list = world.getBiomeProvider().getBiomes(null, x * 16, z * 16, 16, 16);
    for (int i = 0; i < biomes.length; i++) biomes[i] = (byte) Biome.getIdForBiome(list[i]);
    chunk.generateSkylightMap();
    return chunk;
  }

  @Override
  public void populate(int x, int z) {
    // Vanilla populates the area x*16+8 .. x*16+23, which belongs to four loaded chunks.
    nw.features().populate(new WorldAccess(x, z), x, z);
  }

  @Override
  public boolean generateStructures(Chunk chunk, int x, int z) {
    return false;
  }

  @Override
  public List<Biome.SpawnListEntry> getPossibleCreatures(EnumCreatureType type, BlockPos pos) {
    Biome b = world.getBiome(pos);
    return b == null ? Collections.<Biome.SpawnListEntry>emptyList() : b.getSpawnableList(type);
  }

  @Nullable
  @Override
  public BlockPos getNearestStructurePos(
      World w, String name, BlockPos pos, boolean findUnexplored) {
    return null;
  }

  @Override
  public void recreateStructures(Chunk chunk, int x, int z) {}

  @Override
  public boolean isInsideStructure(World w, String name, BlockPos pos) {
    return false;
  }

  /** Writes only into the four chunks that exist when {@code populate(x, z)} runs. */
  private final class WorldAccess implements BlockAccess {
    private final int cx;
    private final int cz;
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

    WorldAccess(int cx, int cz) {
      this.cx = cx;
      this.cz = cz;
    }

    private boolean inside(int x, int y, int z) {
      if (y < 0 || y > 255) return false;
      int bx = x >> 4, bz = z >> 4;
      return bx >= cx && bx <= cx + 1 && bz >= cz && bz <= cz + 1;
    }

    @Override
    public String get(int x, int y, int z) {
      if (!inside(x, y, z)) return null;
      IBlockState st = world.getBlockState(pos.setPos(x, y, z));
      ResourceLocation key = Block.REGISTRY.getNameForObject(st.getBlock());
      if (key == null) return "minecraft:air";
      if (!"minecraft".equals(key.getNamespace())) return key.toString();
      return LegacyBlocks.toModern(key.getPath(), st.getBlock().getMetaFromState(st), false);
    }

    @Override
    public boolean set(int x, int y, int z, String block) {
      if (!inside(x, y, z)) return false;
      return world.setBlockState(pos.setPos(x, y, z), state(block), 2);
    }

    @Override
    public int minY() {
      return 0;
    }

    @Override
    public int maxY() {
      return 256;
    }
  }
}
