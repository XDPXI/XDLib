package dev.xdpxi.xdlib.dimension;

import dev.xdpxi.xdlib.api.v7.dimension.gen.NativeWorld;
import dev.xdpxi.xdlib.api.v7.dimension.worldgen.BiomeDef;
import dev.xdpxi.xdlib.legacy.LegacyBiomes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.world.ChunkPosition;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.biome.WorldChunkManager;

/**
 * Biome source of an XDLib dimension on 1.7.10. The dimension's climate noise picks a {@code
 * BiomeDef}. The game sees that definition's {@code visualBiome}, mapped to a 1.7.10 biome.
 */
final class XdBiomeManager extends WorldChunkManager {
  private final NativeWorld world;
  private final Map<String, BiomeGenBase> byVisual = new HashMap<String, BiomeGenBase>();

  XdBiomeManager(NativeWorld world) {
    super();
    this.world = world;
    for (BiomeDef def : world.dimension().worldGen.biomes.biomes) {
      byVisual.put(def.visualBiome, find(LegacyBiomes.name17(def.visualBiome)));
    }
  }

  private static BiomeGenBase find(String name) {
    for (BiomeGenBase b : BiomeGenBase.getBiomeGenArray()) {
      if (b != null && name.equalsIgnoreCase(b.biomeName)) return b;
    }
    return BiomeGenBase.plains;
  }

  private BiomeGenBase at(int x, int z) {
    BiomeDef def = world.sampler().biomeAt(x, z);
    BiomeGenBase b = byVisual.get(def.visualBiome);
    return b != null ? b : BiomeGenBase.plains;
  }

  @Override
  public List getBiomesToSpawnIn() {
    return new ArrayList<BiomeGenBase>(byVisual.values());
  }

  @Override
  public BiomeGenBase getBiomeGenAt(int x, int z) {
    return at(x, z);
  }

  @Override
  public BiomeGenBase[] getBiomesForGeneration(BiomeGenBase[] reuse, int x, int z, int w, int d) {
    return fill(reuse, x, z, w, d);
  }

  @Override
  public BiomeGenBase[] loadBlockGeneratorData(BiomeGenBase[] reuse, int x, int z, int w, int d) {
    return fill(reuse, x, z, w, d);
  }

  @Override
  public BiomeGenBase[] getBiomeGenAt(
      BiomeGenBase[] reuse, int x, int z, int w, int d, boolean cache) {
    return fill(reuse, x, z, w, d);
  }

  private BiomeGenBase[] fill(BiomeGenBase[] reuse, int x, int z, int w, int d) {
    BiomeGenBase[] out = reuse != null && reuse.length >= w * d ? reuse : new BiomeGenBase[w * d];
    for (int i = 0; i < w; i++) for (int j = 0; j < d; j++) out[i + j * w] = at(x + i, z + j);
    return out;
  }

  @Override
  public boolean areBiomesViable(int x, int z, int radius, List allowed) {
    return allowed.contains(at(x, z));
  }

  @Override
  public ChunkPosition findBiomePosition(int x, int z, int range, List biomes, Random random) {
    return biomes.contains(at(x, z)) ? new ChunkPosition(x, 0, z) : null;
  }
}
