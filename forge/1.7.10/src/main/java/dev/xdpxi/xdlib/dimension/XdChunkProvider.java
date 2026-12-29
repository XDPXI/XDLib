package dev.xdpxi.xdlib.dimension;

import static dev.xdpxi.xdlib.Common.log;

import dev.xdpxi.xdlib.api.v7.dimension.gen.BlockAccess;
import dev.xdpxi.xdlib.api.v7.dimension.gen.BlockSink;
import dev.xdpxi.xdlib.api.v7.dimension.gen.NativeWorld;
import dev.xdpxi.xdlib.legacy.LegacyBlocks;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.block.Block;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.init.Blocks;
import net.minecraft.util.IProgressUpdate;
import net.minecraft.world.ChunkPosition;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;

/**
 * Chunk provider of an XDLib dimension on Forge 1.7.10. Terrain and features come from {@link
 * NativeWorld}, the same engine the other backends use.
 */
final class XdChunkProvider implements IChunkProvider {
  /** A block and its metadata. */
  private static final class Legacy {
    final Block block;
    final int meta;

    Legacy(Block block, int meta) {
      this.block = block;
      this.meta = meta;
    }
  }

  private final World world;
  private final NativeWorld nw;
  private final Map<String, Legacy> blocks = new ConcurrentHashMap<String, Legacy>();

  XdChunkProvider(World world, NativeWorld nw) {
    this.world = world;
    this.nw = nw;
  }

  /** Translates a modern block id to a 1.7.10 block. Unknown blocks become stone, once logged. */
  private Legacy legacy(String id) {
    Legacy l = blocks.get(id);
    if (l != null) return l;
    LegacyBlocks.Entry e = LegacyBlocks.resolve(id, true);
    String key = "minecraft:" + e.name;
    Block b =
        Block.blockRegistry.containsKey(key) ? (Block) Block.blockRegistry.getObject(key) : null;
    if (b == null || (b == Blocks.air && !e.name.equals("air"))) {
      log.warn(
          "[Dimensions] Block '{}' has no equivalent in Minecraft 1.7.10 ({}). Using stone.",
          id,
          nw.dimension().id);
      l = new Legacy(Blocks.stone, 0);
    } else {
      l = new Legacy(b, e.meta);
    }
    blocks.put(id, l);
    return l;
  }

  @Override
  public boolean chunkExists(int x, int z) {
    return true;
  }

  @Override
  public Chunk provideChunk(final int x, final int z) {
    final Chunk chunk = new Chunk(world, x, z);
    final ExtendedBlockStorage[] sections = chunk.getBlockStorageArray();
    final boolean sky = !world.provider.hasNoSky;
    nw.sampler()
        .fillChunk(
            x,
            z,
            new BlockSink() {
              @Override
              public void set(int lx, int y, int lz, String block) {
                if (y < 0 || y > 255) return;
                Legacy l = legacy(block);
                if (l.block == Blocks.air) return;
                int sy = y >> 4;
                if (sections[sy] == null) sections[sy] = new ExtendedBlockStorage(sy << 4, sky);
                sections[sy].func_150818_a(lx, y & 15, lz, l.block);
                if (l.meta != 0) sections[sy].setExtBlockMetadata(lx, y & 15, lz, l.meta);
              }
            });
    byte[] biomes = chunk.getBiomeArray();
    BiomeGenBase[] list =
        world.getWorldChunkManager().loadBlockGeneratorData(null, x * 16, z * 16, 16, 16);
    for (int i = 0; i < biomes.length; i++) biomes[i] = (byte) list[i].biomeID;
    chunk.generateSkylightMap();
    return chunk;
  }

  @Override
  public Chunk loadChunk(int x, int z) {
    return provideChunk(x, z);
  }

  @Override
  public void populate(IChunkProvider provider, int x, int z) {
    // Vanilla populates the area x*16+8 .. x*16+23, which belongs to four loaded chunks.
    nw.features().populate(new WorldAccess(x, z), x, z);
  }

  @Override
  public boolean saveChunks(boolean all, IProgressUpdate progress) {
    return true;
  }

  @Override
  public boolean unloadQueuedChunks() {
    return false;
  }

  @Override
  public boolean canSave() {
    return true;
  }

  @Override
  public String makeString() {
    return "XDLibLevelSource";
  }

  @Override
  public List getPossibleCreatures(EnumCreatureType type, int x, int y, int z) {
    BiomeGenBase b = world.getBiomeGenForCoords(x, z);
    return b == null ? java.util.Collections.emptyList() : b.getSpawnableList(type);
  }

  @Override
  public ChunkPosition func_147416_a(World w, String name, int x, int y, int z) {
    return null;
  }

  @Override
  public int getLoadedChunkCount() {
    return 0;
  }

  @Override
  public void recreateStructures(int x, int z) {}

  @Override
  public void saveExtraData() {}

  /** Writes only into the four chunks that exist when {@code populate(x, z)} runs. */
  private final class WorldAccess implements BlockAccess {
    private final int cx;
    private final int cz;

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
      Block b = world.getBlock(x, y, z);
      String name = Block.blockRegistry.getNameForObject(b);
      if (name == null) return "minecraft:air";
      if (!name.startsWith("minecraft:")) return name;
      return LegacyBlocks.toModern(
          name.substring("minecraft:".length()), world.getBlockMetadata(x, y, z), true);
    }

    @Override
    public boolean set(int x, int y, int z, String block) {
      if (!inside(x, y, z)) return false;
      Legacy l = legacy(block);
      return world.setBlock(x, y, z, l.block, l.meta, 2);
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
