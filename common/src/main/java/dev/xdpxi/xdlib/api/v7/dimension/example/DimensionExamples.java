package dev.xdpxi.xdlib.api.v7.dimension.example;

import dev.xdpxi.xdlib.api.v7.dimension.Dimension;
import dev.xdpxi.xdlib.api.v7.dimension.DimensionType;
import dev.xdpxi.xdlib.api.v7.dimension.Dimensions;
import dev.xdpxi.xdlib.api.v7.dimension.worldgen.*;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Working examples of the Dimensions API, from a few changed blocks to a fully custom world. Call
 * {@link Dimensions#register(Dimension)} from your mod or plugin initializer. Nothing here runs
 * unless you call it.
 */
public final class DimensionExamples {
  private DimensionExamples() {}

  /** An Overworld with an amethyst surface and bigger hills. */
  public static Dimension crystalWorld() {
    return Dimensions.create("mymod:crystal_world")
        .displayName("Crystal World")
        .worldGen(
            WorldGen.preset(WorldGenPreset.OVERWORLD)
                .noise(n -> n.scale(1.5).amplitude(80))
                .surface(s -> s.topBlock(Blocks.AMETHYST_BLOCK).fillerBlock(Blocks.STONE).depth(5))
                .features(f -> f.addTrees().addOres())
                .structures(s -> s.addVanillaStructures()))
        .build();
  }

  /** The vanilla Nether generator in its own dimension. Nothing is rebuilt. */
  public static Dimension vanillaNetherCopy() {
    return Dimensions.create("mymod:hell_two")
        .type(DimensionType.Base.NETHER)
        .worldGen(WorldGenPreset.NETHER)
        .build();
  }

  /** A dimension with its own noise, biomes, caves, ores, trees and a custom structure. */
  public static Dimension fullyCustom() {
    Map<String, Object> glowConfig = new LinkedHashMap<>();
    glowConfig.put("size", 6);
    glowConfig.put("discard_chance_on_air_exposure", 0.0);
    glowConfig.put("targets", new java.util.ArrayList<Object>());

    return Dimensions.create("mymod:shardlands")
        .displayName("The Shardlands")
        .type(
            t ->
                t.ambientLight(0.05)
                    .heightRange(-64, 384)
                    .coordinateScale(2.0)
                    .piglinSafe(false)
                    .bedWorks(false)
                    .respawnAnchorWorks(true))
        .time(tm -> tm.alwaysNight())
        .weather(w -> w.clear())
        .sky(s -> s.sky(0x1a1030).fog(0x3a2a5a).water(0x6a4ad0).waterFog(0x201040))
        .respawn(r -> r.respawnDimension("mymod:crystal_world"))
        .gameRule("doFireTick", false)
        .gameRule("randomTickSpeed", 6)
        .worldGen(
            WorldGen.custom()
                .noise(
                    n ->
                        n.baseHeight(90)
                            .amplitude(60)
                            .smoothing(16)
                            .layers(
                                NoiseLayer.of(NoiseType.PERLIN, 0.004, 1.0).octaves(3),
                                NoiseLayer.of(NoiseType.RIDGED, 0.012, 0.5)
                                    .octaves(3)
                                    .seedOffset(7)
                                    .op(NoiseOp.ADD))
                            .profile(
                                new ProfilePoint(-1.0, -0.4),
                                new ProfilePoint(-0.2, 0.0),
                                new ProfilePoint(0.4, 0.1),
                                new ProfilePoint(1.0, 1.2)))
                .caves(c -> c.threshold(0.32).frequency(0.025).range(-56, 70))
                .fluids(f -> f.seaFluid(Blocks.WATER).seaLevel(80))
                .surface(
                    s ->
                        s.stoneBlock(Blocks.STONE)
                            .deepBlock(Blocks.DEEPSLATE, 0)
                            .topBlock(Blocks.GRASS_BLOCK)
                            .fillerBlock(Blocks.DIRT)
                            .underwaterBlock(Blocks.SAND)
                            .depth(4)
                            .rule(
                                SurfaceRule.of(Blocks.CALCITE)
                                    .y(150, 400)
                                    .noise(0.04, 0.2, 1.0)))
                .biomes(
                    b ->
                        b.clear()
                            .add(
                                "meadow",
                                m ->
                                    m.displayName("Shard Meadow")
                                        .temperature(0.7)
                                        .downfall(0.5)
                                        .humidityRange(-0.2, 1.0)
                                        .visualBiome("minecraft:meadow")
                                        .colors(0x8060d0, 0xb090f0, 0x6a4ad0, 0x201040))
                            .add(
                                "barrens",
                                m ->
                                    m.displayName("Amethyst Barrens")
                                        .temperature(1.2)
                                        .downfall(0.0)
                                        .humidityRange(-1.0, -0.2)
                                        .visualBiome("minecraft:badlands")
                                        .surface(
                                            new SurfaceConfig()
                                                .topBlock(Blocks.AMETHYST_BLOCK)
                                                .fillerBlock(Blocks.CALCITE)
                                                .depth(3))))
                .features(
                    f ->
                        f.addTree(Blocks.BIRCH_LOG, Blocks.BIRCH_LEAVES, 5, 8)
                            .addVegetation()
                            .addOre(Blocks.DIAMOND_ORE, 6, 4, -64, 16)
                            .addOre(
                                o -> {
                                  o.block = Blocks.AMETHYST_BLOCK;
                                  o.size = 14;
                                  o.placement.count(6).heights(-32, 60).triangle();
                                })
                            .addLakes()
                            .addLavaPools())
                .structures(
                    s ->
                        s.addCustomStructure(
                            "watchtower",
                            t ->
                                t.templateResource("/data/mymod/structures/watchtower.nbt")
                                    .spread(24, 8)
                                    .frequency(0.8)
                                    .biomes("meadow"))))
        .build();
  }

  /** Registers all examples. Template files are only read when the datapack backend writes them. */
  public static void registerAll() {
    Dimensions.registerAll(crystalWorld(), vanillaNetherCopy());
  }
}
