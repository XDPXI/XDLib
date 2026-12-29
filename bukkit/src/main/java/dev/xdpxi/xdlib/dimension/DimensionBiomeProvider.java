package dev.xdpxi.xdlib.dimension;

import dev.xdpxi.xdlib.api.v7.dimension.worldgen.BiomeDef;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.block.Biome;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.WorldInfo;

/**
 * Chooses the biome from the dimension's climate noise. Bukkit cannot add biomes, so each custom
 * biome shows as its {@code visualBiome}. The custom biome still drives surface blocks and
 * features.
 */
final class DimensionBiomeProvider extends BiomeProvider {
  private final SamplerHolder holder;
  private final ConcurrentHashMap<String, Biome> cache = new ConcurrentHashMap<>();

  DimensionBiomeProvider(SamplerHolder holder) {
    this.holder = holder;
  }

  @Override
  public Biome getBiome(WorldInfo info, int x, int y, int z) {
    BiomeDef b = holder.sampler(info.getSeed()).biomeAt(x, z);
    return resolve(b.visualBiome);
  }

  @Override
  public List<Biome> getBiomes(WorldInfo info) {
    Set<Biome> out = new LinkedHashSet<>();
    for (BiomeDef b : holder.dimension().worldGen.biomes.biomes) out.add(resolve(b.visualBiome));
    return new ArrayList<>(out);
  }

  private Biome resolve(String id) {
    Biome b = cache.get(id);
    if (b == null) {
      NamespacedKey key = NamespacedKey.fromString(id);
      b = key == null ? null : Registry.BIOME.get(key);
      if (b == null) b = Registry.BIOME.get(NamespacedKey.minecraft("plains"));
      cache.put(id, b);
    }
    return b;
  }

  /** True when the server has the biome. */
  static boolean exists(String id) {
    NamespacedKey key = NamespacedKey.fromString(id);
    return key != null && Registry.BIOME.get(key) != null;
  }
}
