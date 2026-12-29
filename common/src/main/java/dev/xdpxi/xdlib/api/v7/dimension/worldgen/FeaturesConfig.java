package dev.xdpxi.xdlib.api.v7.dimension.worldgen;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** The features (trees, plants, ores, lakes and more) generated in every biome of a dimension. */
public class FeaturesConfig {
  /** Which ore and plant set the {@code addOres()} family uses. Set by the preset. */
  public WorldGenPreset style = WorldGenPreset.CUSTOM;

  public List<FeatureDef> features = new ArrayList<>();

  /** Native backends: let the platform run its own decorations for the visual biome. */
  public boolean vanillaDecorations = false;

  public FeaturesConfig() {}

  public FeaturesConfig(WorldGenPreset style) {
    this.style = style;
  }

  /** Adds oak style trees. */
  public FeaturesConfig addTrees() {
    return addTrees(t -> {});
  }

  public FeaturesConfig addTrees(Consumer<FeatureDef> c) {
    FeatureDef t = FeatureDef.tree(Blocks.OAK_LOG, Blocks.OAK_LEAVES, 4, 6);
    t.name = "trees";
    t.placement = Placement.surface(2).rarity(0);
    t.placement.step = GenerationStep.VEGETAL_DECORATION;
    c.accept(t);
    features.add(t);
    return this;
  }

  /** Adds a tree with the given blocks. */
  public FeaturesConfig addTree(String trunk, String leaves, int minHeight, int maxHeight) {
    FeatureDef t = FeatureDef.tree(trunk, leaves, minHeight, maxHeight);
    t.name = "tree_" + features.size();
    features.add(t);
    return this;
  }

  public FeaturesConfig addGrass() {
    FeatureDef g = FeatureDef.patch(Blocks.SHORT_GRASS, 32, 2);
    g.name = "grass";
    features.add(g);
    return this;
  }

  public FeaturesConfig addFlowers() {
    FeatureDef d = FeatureDef.patch(Blocks.DANDELION, 16, 1);
    d.name = "dandelions";
    d.placement.rarity = 2;
    FeatureDef p = FeatureDef.patch(Blocks.POPPY, 16, 1);
    p.name = "poppies";
    p.placement.rarity = 3;
    features.add(d);
    features.add(p);
    return this;
  }

  /** Grass and flowers. */
  public FeaturesConfig addVegetation() {
    return addGrass().addFlowers();
  }

  public FeaturesConfig addPlant(String block, int count) {
    FeatureDef f = FeatureDef.patch(block, 16, count);
    f.name = "plant_" + features.size();
    features.add(f);
    return this;
  }

  /** Adds the standard ore set for the preset style. */
  public FeaturesConfig addOres() {
    switch (style) {
      case NETHER:
        addOre(Blocks.NETHER_QUARTZ_ORE, 14, 16, 10, 117);
        addOre(Blocks.NETHER_GOLD_ORE, 10, 10, 10, 117);
        addOre(Blocks.ANCIENT_DEBRIS, 3, 1, 8, 22);
        break;
      case END:
        break;
      default:
        FeatureDef coal = FeatureDef.ore(Blocks.COAL_ORE, 17, 20, 0, 192);
        coal.name = "ore_coal";
        coal.deepBlock = Blocks.DEEPSLATE_COAL_ORE;
        FeatureDef iron = FeatureDef.ore(Blocks.IRON_ORE, 9, 10, -64, 72);
        iron.name = "ore_iron";
        iron.deepBlock = Blocks.DEEPSLATE_IRON_ORE;
        FeatureDef copper = FeatureDef.ore(Blocks.COPPER_ORE, 10, 8, -16, 112);
        copper.name = "ore_copper";
        copper.deepBlock = Blocks.DEEPSLATE_COPPER_ORE;
        FeatureDef gold = FeatureDef.ore(Blocks.GOLD_ORE, 9, 4, -64, 32);
        gold.name = "ore_gold";
        gold.deepBlock = Blocks.DEEPSLATE_GOLD_ORE;
        FeatureDef redstone = FeatureDef.ore(Blocks.REDSTONE_ORE, 8, 4, -64, 15);
        redstone.name = "ore_redstone";
        redstone.deepBlock = Blocks.DEEPSLATE_REDSTONE_ORE;
        FeatureDef lapis = FeatureDef.ore(Blocks.LAPIS_ORE, 7, 2, -64, 64);
        lapis.name = "ore_lapis";
        lapis.deepBlock = Blocks.DEEPSLATE_LAPIS_ORE;
        lapis.placement.triangle();
        FeatureDef diamond = FeatureDef.ore(Blocks.DIAMOND_ORE, 8, 5, -64, 16);
        diamond.name = "ore_diamond";
        diamond.deepBlock = Blocks.DEEPSLATE_DIAMOND_ORE;
        diamond.airExposureDiscard = 0.5;
        diamond.placement.triangle();
        features.add(coal);
        features.add(iron);
        features.add(copper);
        features.add(gold);
        features.add(redstone);
        features.add(lapis);
        features.add(diamond);
    }
    return this;
  }

  /** Adds one ore. {@code count} is veins per chunk. */
  public FeaturesConfig addOre(String block, int size, int count, int minY, int maxY) {
    FeatureDef f = FeatureDef.ore(block, size, count, minY, maxY);
    f.name = "ore_" + features.size();
    features.add(f);
    return this;
  }

  public FeaturesConfig addOre(Consumer<FeatureDef> c) {
    FeatureDef f = FeatureDef.ore(Blocks.COAL_ORE, 8, 8, 0, 64);
    f.name = "ore_" + features.size();
    c.accept(f);
    features.add(f);
    return this;
  }

  /** Water lakes on the surface. One in every 4 chunks. */
  public FeaturesConfig addLakes() {
    FeatureDef f = FeatureDef.lake(Blocks.WATER, 4);
    f.name = "lake_water";
    features.add(f);
    return this;
  }

  /** Lava pools on the surface. One in every 8 chunks. */
  public FeaturesConfig addLavaPools() {
    FeatureDef f = FeatureDef.lake(Blocks.LAVA, 8);
    f.name = "lake_lava";
    features.add(f);
    return this;
  }

  public FeaturesConfig addSprings() {
    FeatureDef w = FeatureDef.spring(Blocks.WATER, 25, 0, 192);
    w.name = "spring_water";
    FeatureDef l = FeatureDef.spring(Blocks.LAVA, 20, -64, 56);
    l.name = "spring_lava";
    features.add(w);
    features.add(l);
    return this;
  }

  /** Adds a feature that generates at a y range inside the ground, such as a custom deposit. */
  public FeaturesConfig addUndergroundFeature(Consumer<FeatureDef> c) {
    FeatureDef f = FeatureDef.ore(Blocks.AMETHYST_BLOCK, 12, 4, -64, 40);
    f.name = "underground_" + features.size();
    f.placement.step = GenerationStep.UNDERGROUND_DECORATION;
    c.accept(f);
    features.add(f);
    return this;
  }

  public FeaturesConfig addCustomFeature(FeatureDef f) {
    if (f.name == null) f.name = "custom_" + features.size();
    features.add(f);
    return this;
  }

  public FeaturesConfig addCustomFeature(
      String name, String configuredType, Map<String, Object> config, Placement placement) {
    FeatureDef f = FeatureDef.custom(configuredType, config);
    f.name = name;
    f.placement = placement;
    features.add(f);
    return this;
  }

  /** Adds an existing placed feature by id. Datapack backends only. */
  public FeaturesConfig addVanillaFeature(String placedFeatureId, GenerationStep step) {
    features.add(FeatureDef.vanilla(placedFeatureId, step));
    return this;
  }

  /** Lets native platforms run their own decorations (trees, flowers, ores) for each biome. */
  public FeaturesConfig vanillaDecorations(boolean v) {
    vanillaDecorations = v;
    return this;
  }

  public FeaturesConfig clear() {
    features.clear();
    return this;
  }

  public FeaturesConfig remove(String name) {
    features.removeIf(f -> name.equals(f.name));
    return this;
  }
}
