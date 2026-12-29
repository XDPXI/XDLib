package dev.xdpxi.xdlib.api.v7.dimension.worldgen;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** One generated feature: what it is and where it goes. Create with the static factories. */
public class FeatureDef {
  public String name;
  public FeatureKind kind = FeatureKind.TREE;
  public Placement placement = new Placement();

  /** Restrict to these biome ids. Empty means every biome of the dimension. */
  public List<String> biomes = new ArrayList<>();

  /** Main block: ore block, plant block, or fluid. */
  public String block;

  /** ORE: deep variant used where the stone block is the deep block. */
  public String deepBlock;

  /** ORE: blocks that can be replaced. Empty means stone and deepslate. */
  public List<String> replaces = new ArrayList<>();

  /** ORE: vein size. PATCH: attempts per patch. */
  public int size = 8;

  /** ORE: chance a block next to air is skipped, 0 to 1. */
  public double airExposureDiscard = 0.0;

  /** PATCH: horizontal spread in blocks. */
  public int spread = 7;

  /** TREE: trunk block. */
  public String trunkBlock = Blocks.OAK_LOG;

  /** TREE: leaves block. */
  public String leavesBlock = Blocks.OAK_LEAVES;

  /** TREE: sapling that must be able to survive at the spot. */
  public String sapling = "minecraft:oak_sapling";

  public int minHeight = 4;
  public int maxHeight = 6;
  public int foliageRadius = 2;

  /** TREE: ground the tree grows on. Empty means grass, dirt and similar. */
  public List<String> ground = new ArrayList<>();

  /** VANILLA: the placed feature id, such as {@code minecraft:ore_diamond}. */
  public String placedFeature;

  /** CUSTOM: configured feature type, such as {@code minecraft:ore}. */
  public String configuredType;

  /** CUSTOM: configured feature config object. Copied into the datapack as is. */
  public Map<String, Object> config = new LinkedHashMap<>();

  public FeatureDef name(String v) {
    name = v;
    return this;
  }

  public FeatureDef placement(Placement v) {
    placement = v;
    return this;
  }

  public FeatureDef biomes(String... ids) {
    for (String s : ids) biomes.add(s);
    return this;
  }

  public FeatureDef step(GenerationStep s) {
    placement.step = s;
    return this;
  }

  public static FeatureDef tree(String trunk, String leaves, int minHeight, int maxHeight) {
    FeatureDef f = new FeatureDef();
    f.kind = FeatureKind.TREE;
    f.trunkBlock = trunk;
    f.leavesBlock = leaves;
    f.minHeight = minHeight;
    f.maxHeight = maxHeight;
    f.placement = Placement.surface(3).rarity(0);
    return f;
  }

  public static FeatureDef ore(String block, int size, int count, int minY, int maxY) {
    FeatureDef f = new FeatureDef();
    f.kind = FeatureKind.ORE;
    f.block = block;
    f.size = size;
    f.placement = Placement.range(count, minY, maxY);
    return f;
  }

  public static FeatureDef patch(String block, int tries, int count) {
    FeatureDef f = new FeatureDef();
    f.kind = FeatureKind.PATCH;
    f.block = block;
    f.size = tries;
    f.placement = Placement.surface(count);
    return f;
  }

  public static FeatureDef lake(String fluid, int rarity) {
    FeatureDef f = new FeatureDef();
    f.kind = FeatureKind.LAKE;
    f.block = fluid;
    f.placement = Placement.surface(1).rarity(rarity).step(GenerationStep.LAKES);
    return f;
  }

  public static FeatureDef spring(String fluid, int count, int minY, int maxY) {
    FeatureDef f = new FeatureDef();
    f.kind = FeatureKind.SPRING;
    f.block = fluid;
    f.placement = Placement.range(count, minY, maxY).step(GenerationStep.FLUID_SPRINGS);
    return f;
  }

  public static FeatureDef vanilla(String placedFeatureId, GenerationStep step) {
    FeatureDef f = new FeatureDef();
    f.kind = FeatureKind.VANILLA;
    f.placedFeature = placedFeatureId;
    f.placement.step = step;
    return f;
  }

  public static FeatureDef custom(String configuredType, Map<String, Object> config) {
    FeatureDef f = new FeatureDef();
    f.kind = FeatureKind.CUSTOM;
    f.configuredType = configuredType;
    f.config = new LinkedHashMap<>(config);
    return f;
  }

  /** The step this feature runs in: explicit, or the natural step for its kind. */
  public GenerationStep effectiveStep() {
    if (placement != null && placement.step != null) return placement.step;
    switch (kind) {
      case ORE:
        return GenerationStep.UNDERGROUND_ORES;
      case LAKE:
        return GenerationStep.LAKES;
      case SPRING:
        return GenerationStep.FLUID_SPRINGS;
      default:
        return GenerationStep.VEGETAL_DECORATION;
    }
  }
}
