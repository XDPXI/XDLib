package dev.xdpxi.xdlib.dimension;

import com.mojang.serialization.Codec;
import dev.xdpxi.xdlib.api.v7.dimension.gen.NativeWorld;
import dev.xdpxi.xdlib.api.v7.dimension.worldgen.BiomeDef;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.util.Identifier;
import net.minecraft.util.registry.Registry;
import net.minecraft.util.registry.RegistryEntry;
import net.minecraft.util.registry.RegistryKey;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.source.BiomeSource;
import net.minecraft.world.biome.source.util.MultiNoiseUtil;

/**
 * Biome source of an XDLib dimension. The dimension's climate noise picks a {@link BiomeDef}. The
 * game sees that definition's {@code visualBiome}, a vanilla biome.
 */
final class FabricBiomeSource extends BiomeSource {
  private final NativeWorld world;
  private final Map<String, RegistryEntry<Biome>> byVisual = new LinkedHashMap<>();
  private final RegistryEntry<Biome> fallback;

  FabricBiomeSource(NativeWorld world, Registry<Biome> biomes) {
    super(entries(world, biomes));
    this.world = world;
    RegistryEntry<Biome> fb = null;
    for (BiomeDef def : world.dimension().worldGen.biomes.biomes) {
      RegistryEntry<Biome> h = lookup(biomes, def.visualBiome);
      byVisual.put(def.visualBiome, h);
      if (fb == null) fb = h;
    }
    this.fallback = fb != null ? fb : lookup(biomes, "minecraft:plains");
  }

  private static List<RegistryEntry<Biome>> entries(NativeWorld world, Registry<Biome> biomes) {
    List<RegistryEntry<Biome>> out = new ArrayList<>();
    for (BiomeDef def : world.dimension().worldGen.biomes.biomes) {
      RegistryEntry<Biome> h = lookup(biomes, def.visualBiome);
      if (!out.contains(h)) out.add(h);
    }
    if (out.isEmpty()) out.add(lookup(biomes, "minecraft:plains"));
    return out;
  }

  static RegistryEntry<Biome> lookup(Registry<Biome> biomes, String id) {
    RegistryKey<Biome> key = RegistryKey.of(Registry.BIOME_KEY, new Identifier(id));
    return biomes
        .getEntry(key)
        .orElseGet(() ->
            biomes.entryOf(RegistryKey.of(Registry.BIOME_KEY, new Identifier("minecraft:plains"))));
  }

  @Override
  protected Codec<? extends BiomeSource> getCodec() {
    // Never saved: the dimension is not part of the world generation settings in level.dat.
    return Codec.unit(() -> this);
  }

  @Override
  public RegistryEntry<Biome> getBiome(
      int qx, int qy, int qz, MultiNoiseUtil.MultiNoiseSampler sampler) {
    BiomeDef def = world.sampler().biomeAt((qx << 2) + 2, (qz << 2) + 2);
    RegistryEntry<Biome> h = byVisual.get(def.visualBiome);
    return h != null ? h : fallback;
  }
}
