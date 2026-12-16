package dev.xdpxi.xdlib.dimension;

import com.mojang.serialization.Codec;
import dev.xdpxi.xdlib.api.v7.dimension.gen.NativeWorld;
import dev.xdpxi.xdlib.api.v7.dimension.worldgen.BiomeDef;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

/**
 * Biome source of an XDLib dimension. The dimension's own climate noise picks a {@link BiomeDef}.
 * The game sees that definition's {@code visualBiome}, a vanilla biome.
 */
final class XdBiomeSource extends BiomeSource {
  private final NativeWorld world;
  private final Map<String, Holder<Biome>> byVisual;
  private final Holder<Biome> fallback;

  XdBiomeSource(NativeWorld world, Registry<Biome> biomes) {
    super(holders(world, biomes));
    this.world = world;
    this.byVisual = new LinkedHashMap<>();
    Holder<Biome> fb = null;
    for (BiomeDef def : world.dimension().worldGen.biomes.biomes) {
      Holder<Biome> h = lookup(biomes, def.visualBiome);
      byVisual.put(def.visualBiome, h);
      if (fb == null) fb = h;
    }
    this.fallback = fb != null ? fb : lookup(biomes, "minecraft:plains");
  }

  private static List<Holder<Biome>> holders(NativeWorld world, Registry<Biome> biomes) {
    List<Holder<Biome>> out = new ArrayList<>();
    for (BiomeDef def : world.dimension().worldGen.biomes.biomes) {
      Holder<Biome> h = lookup(biomes, def.visualBiome);
      if (!out.contains(h)) out.add(h);
    }
    if (out.isEmpty()) out.add(lookup(biomes, "minecraft:plains"));
    return out;
  }

  static Holder<Biome> lookup(Registry<Biome> biomes, String id) {
    ResourceKey<Biome> key = ResourceKey.create(Registry.BIOME_REGISTRY, new ResourceLocation(id));
    return biomes
        .getHolder(key)
        .orElseGet(
            () ->
                biomes.getHolderOrThrow(
                    ResourceKey.create(Registry.BIOME_REGISTRY, new ResourceLocation("minecraft:plains"))));
  }

  @Override
  protected Codec<? extends BiomeSource> codec() {
    // Never saved: the dimension is not part of the world generation settings in level.dat.
    return Codec.unit(() -> this);
  }

  @Override
  public Holder<Biome> getNoiseBiome(int qx, int qy, int qz, Climate.Sampler sampler) {
    BiomeDef def = world.sampler().biomeAt((qx << 2) + 2, (qz << 2) + 2);
    Holder<Biome> h = byVisual.get(def.visualBiome);
    return h != null ? h : fallback;
  }
}
