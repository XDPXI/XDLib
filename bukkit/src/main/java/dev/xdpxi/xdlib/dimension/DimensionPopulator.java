package dev.xdpxi.xdlib.dimension;

import static dev.xdpxi.xdlib.Common.log;

import dev.xdpxi.xdlib.api.v7.dimension.Dimension;
import dev.xdpxi.xdlib.api.v7.dimension.gen.BlockAccess;
import dev.xdpxi.xdlib.api.v7.dimension.gen.NativeFeatures;
import dev.xdpxi.xdlib.api.v7.dimension.gen.StructurePlacement;
import dev.xdpxi.xdlib.api.v7.dimension.gen.TerrainSampler;
import dev.xdpxi.xdlib.api.v7.dimension.worldgen.StructureDef;
import dev.xdpxi.xdlib.api.v7.dimension.worldgen.StructureTemplate;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.structure.Mirror;
import org.bukkit.block.structure.StructureRotation;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.generator.LimitedRegion;
import org.bukkit.generator.WorldInfo;
import org.bukkit.structure.Structure;
import org.bukkit.util.BlockVector;

/** Places the dimension's features and custom structures after a chunk's terrain exists. */
final class DimensionPopulator extends BlockPopulator {
  /** Widest template the native backend can place: 16 blocks of buffer on each side of a chunk. */
  static final int MAX_TEMPLATE_SIZE = 48;

  private final SamplerHolder holder;
  private final BlockCache blocks;
  private final Map<StructureTemplate, Structure> loaded = new ConcurrentHashMap<>();
  private final Map<StructureTemplate, Boolean> failed = new ConcurrentHashMap<>();

  DimensionPopulator(SamplerHolder holder, BlockCache blocks) {
    this.holder = holder;
    this.blocks = blocks;
  }

  @Override
  public void populate(
      WorldInfo info, Random random, int chunkX, int chunkZ, LimitedRegion region) {
    NativeFeatures features = holder.features(info.getSeed());
    BlockAccess access = new RegionAccess(region, blocks, info.getMinHeight(), info.getMaxHeight());
    features.populate(access, chunkX, chunkZ);
    Dimension d = holder.dimension();
    if (d.worldGen.structures.custom.isEmpty()) return;
    TerrainSampler sampler = holder.sampler(info.getSeed());
    for (StructureDef def : d.worldGen.structures.custom) {
      if (!StructurePlacement.startsIn(def, holder.seed(), chunkX, chunkZ)) continue;
      try {
        placeStructure(def, region, access, sampler, chunkX, chunkZ);
      } catch (RuntimeException e) {
        log.warn(
            "[Dimensions] Structure {} failed at chunk {},{}: {}",
            def.id,
            chunkX,
            chunkZ,
            e.toString());
      }
    }
  }

  private void placeStructure(
      StructureDef def,
      LimitedRegion region,
      BlockAccess access,
      TerrainSampler sampler,
      int chunkX,
      int chunkZ) {
    Random rng =
        new Random(
            holder.seed()
                ^ (chunkX * 341873128712L)
                ^ (chunkZ * 132897987541L)
                ^ StructurePlacement.salt(def));
    if (!def.biomes.isEmpty()) {
      String biome = sampler.biomeAt((chunkX << 4) + 8, (chunkZ << 4) + 8).id;
      if (!def.biomes.contains(biome)) return;
    }
    StructureTemplate tpl = StructurePlacement.pick(def, rng);
    Structure s = load(def, tpl);
    if (s == null) return;
    BlockVector size = s.getSize();
    if (size.getBlockX() > MAX_TEMPLATE_SIZE || size.getBlockZ() > MAX_TEMPLATE_SIZE) {
      if (failed.put(tpl, Boolean.TRUE) == null)
        log.warn(
            "[Dimensions] Structure {} is {}x{} blocks wide. The native backend places at most {}x{}.",
            def.id,
            size.getBlockX(),
            size.getBlockZ(),
            MAX_TEMPLATE_SIZE,
            MAX_TEMPLATE_SIZE);
      return;
    }
    int ox = (chunkX << 4) + 8 - size.getBlockX() / 2;
    int oz = (chunkZ << 4) + 8 - size.getBlockZ() / 2;
    int y;
    if (def.onSurface) {
      int top =
          NativeFeatures.surfaceY(access, ox + size.getBlockX() / 2, oz + size.getBlockZ() / 2);
      if (top == Integer.MIN_VALUE) return;
      y = top + def.startY;
    } else {
      y = def.startY;
    }
    if (def.minY != null && y < def.minY) return;
    if (def.maxY != null && y > def.maxY) return;
    int minY = holder.dimension().type.minY;
    int maxY = minY + holder.dimension().type.height;
    if (y < minY || y + size.getBlockY() > maxY) return;
    if (!region.isInRegion(ox, y, oz)
        || !region.isInRegion(
            ox + size.getBlockX() - 1, y + size.getBlockY() - 1, oz + size.getBlockZ() - 1)) return;
    s.place(
        region,
        new BlockVector(ox, y, oz),
        false,
        StructureRotation.NONE,
        Mirror.NONE,
        -1,
        1.0f,
        rng);
  }

  private Structure load(StructureDef def, StructureTemplate tpl) {
    Structure s = loaded.get(tpl);
    if (s != null) return s;
    if (failed.containsKey(tpl)) return null;
    try {
      byte[] nbt = tpl.bytes();
      s = org.bukkit.Bukkit.getStructureManager().loadStructure(new ByteArrayInputStream(nbt));
      loaded.put(tpl, s);
      return s;
    } catch (IOException | RuntimeException e) {
      failed.put(tpl, Boolean.TRUE);
      log.error("[Dimensions] Cannot load a template of structure {}: {}", def.id, e.toString());
      return null;
    }
  }

  /** Adapts a limited region to {@link BlockAccess}. */
  private static final class RegionAccess implements BlockAccess {
    private final LimitedRegion region;
    private final BlockCache blocks;
    private final int min;
    private final int max;

    RegionAccess(LimitedRegion region, BlockCache blocks, int min, int max) {
      this.region = region;
      this.blocks = blocks;
      this.min = min;
      this.max = max;
    }

    @Override
    public String get(int x, int y, int z) {
      if (y < min || y >= max || !region.isInRegion(x, y, z)) return null;
      return region.getType(x, y, z).getKey().toString();
    }

    @Override
    public boolean set(int x, int y, int z, String block) {
      if (y < min || y >= max || !region.isInRegion(x, y, z)) return false;
      BlockData data = blocks.get(block);
      region.setBlockData(x, y, z, data);
      return true;
    }

    @Override
    public int minY() {
      return min;
    }

    @Override
    public int maxY() {
      return max;
    }
  }
}
