package dev.xdpxi.xdlib.dimension;

import dev.xdpxi.xdlib.api.v7.dimension.gen.NativeWorld;
import dev.xdpxi.xdlib.api.v7.dimension.worldgen.BiomeDef;
import dev.xdpxi.xdlib.legacy.LegacyBiomes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import javax.annotation.Nullable;
import net.minecraft.init.Biomes;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeProvider;

/**
 * Biome source of an XDLib dimension on 1.12.2. The dimension's climate noise picks a {@code
 * BiomeDef}. The game sees that definition's {@code visualBiome}, mapped to a 1.12.2 biome.
 */
final class XdBiomeProvider extends BiomeProvider {
  private final NativeWorld world;
  private final Map<String, Biome> byVisual = new HashMap<String, Biome>();

  XdBiomeProvider(NativeWorld world) {
    super();
    this.world = world;
    for (BiomeDef def : world.dimension().worldGen.biomes.biomes) {
      Biome b =
          Biome.REGISTRY.getObject(
              new ResourceLocation("minecraft", LegacyBiomes.name112(def.visualBiome)));
      byVisual.put(def.visualBiome, b != null ? b : Biomes.PLAINS);
    }
  }

  private Biome at(int x, int z) {
    BiomeDef def = world.sampler().biomeAt(x, z);
    Biome b = byVisual.get(def.visualBiome);
    return b != null ? b : Biomes.PLAINS;
  }

  @Override
  public List<Biome> getBiomesToSpawnIn() {
    return new ArrayList<Biome>(byVisual.values());
  }

  @Override
  public Biome getBiome(BlockPos pos) {
    return at(pos.getX(), pos.getZ());
  }

  @Override
  public Biome getBiome(BlockPos pos, Biome defaultBiome) {
    return at(pos.getX(), pos.getZ());
  }

  @Override
  public Biome[] getBiomesForGeneration(Biome[] biomes, int x, int z, int width, int height) {
    return fill(biomes, x, z, width, height);
  }

  @Override
  public Biome[] getBiomes(@Nullable Biome[] oldBiomeList, int x, int z, int width, int depth) {
    return fill(oldBiomeList, x, z, width, depth);
  }

  @Override
  public Biome[] getBiomes(
      @Nullable Biome[] listToReuse, int x, int z, int width, int length, boolean cacheFlag) {
    return fill(listToReuse, x, z, width, length);
  }

  private Biome[] fill(@Nullable Biome[] reuse, int x, int z, int width, int length) {
    Biome[] out =
        reuse != null && reuse.length >= width * length ? reuse : new Biome[width * length];
    for (int i = 0; i < width; i++)
      for (int j = 0; j < length; j++) out[i + j * width] = at(x + i, z + j);
    return out;
  }

  @Override
  public boolean areBiomesViable(int x, int z, int radius, List<Biome> allowed) {
    return allowed.contains(at(x, z));
  }

  @Nullable
  @Override
  public BlockPos findBiomePosition(int x, int z, int range, List<Biome> biomes, Random random) {
    return biomes.contains(at(x, z)) ? new BlockPos(x, 0, z) : null;
  }
}
