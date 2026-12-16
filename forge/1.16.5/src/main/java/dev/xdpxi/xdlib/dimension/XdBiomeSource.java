package dev.xdpxi.xdlib.dimension;

import com.mojang.serialization.Codec;
import dev.xdpxi.xdlib.api.v7.dimension.gen.NativeWorld;
import dev.xdpxi.xdlib.api.v7.dimension.worldgen.BiomeDef;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.registry.Registry;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.provider.BiomeProvider;

/**
 * Biome source of an XDLib dimension. The dimension's climate noise picks a {@link BiomeDef}. The
 * game sees that definition's {@code visualBiome}, a vanilla biome.
 */
final class XdBiomeSource extends BiomeProvider {
  private final NativeWorld world;
  private final Map<String, Biome> byVisual = new LinkedHashMap<String, Biome>();
  private final Biome fallback;

  XdBiomeSource(NativeWorld world, Registry<Biome> biomes) {
    super(list(world, biomes));
    this.world = world;
    Biome fb = null;
    for (BiomeDef def : world.dimension().worldGen.biomes.biomes) {
      Biome b = lookup(biomes, def.visualBiome);
      byVisual.put(def.visualBiome, b);
      if (fb == null) fb = b;
    }
    this.fallback = fb != null ? fb : lookup(biomes, "minecraft:plains");
  }

  private static List<Biome> list(NativeWorld world, Registry<Biome> biomes) {
    List<Biome> out = new ArrayList<Biome>();
    for (BiomeDef def : world.dimension().worldGen.biomes.biomes) {
      Biome b = lookup(biomes, def.visualBiome);
      if (!out.contains(b)) out.add(b);
    }
    if (out.isEmpty()) out.add(lookup(biomes, "minecraft:plains"));
    return out;
  }

  static Biome lookup(Registry<Biome> biomes, String id) {
    Biome b = biomes.get(new ResourceLocation(id));
    return b != null ? b : biomes.get(new ResourceLocation("minecraft:plains"));
  }

  @Override
  protected Codec<? extends BiomeProvider> codec() {
    // Never saved: the dimension is not part of the world generation settings in level.dat.
    final BiomeProvider self = this;
    return Codec.unit(() -> self);
  }

  @Override
  public BiomeProvider withSeed(long seed) {
    return this;
  }

  @Override
  public Biome getNoiseBiome(int qx, int qy, int qz) {
    BiomeDef def = world.sampler().biomeAt((qx << 2) + 2, (qz << 2) + 2);
    Biome b = byVisual.get(def.visualBiome);
    return b != null ? b : fallback;
  }
}
