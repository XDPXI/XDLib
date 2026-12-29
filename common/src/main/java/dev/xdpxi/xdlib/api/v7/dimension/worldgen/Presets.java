package dev.xdpxi.xdlib.api.v7.dimension.worldgen;

import dev.xdpxi.xdlib.api.v7.dimension.worldgen.BiomeDef.Precipitation;

/** Default values of the built-in {@link WorldGenPreset}s. */
final class Presets {
  private Presets() {}

  static void apply(WorldGen g, WorldGenPreset p) {
    g.preset = p;
    g.noise = new NoiseConfig();
    g.surface = new SurfaceConfig();
    g.caves = new CaveConfig();
    g.fluids = new FluidConfig();
    g.biomes = new BiomeConfig();
    g.features = new FeaturesConfig(p);
    g.structures = new StructuresConfig(p);
    g.touched.clear();
    switch (p) {
      case OVERWORLD:
        overworld(g);
        break;
      case NETHER:
        nether(g);
        break;
      case END:
        end(g);
        break;
      default:
        custom(g);
    }
  }

  private static void custom(WorldGen g) {
    g.biomes.add(BiomeDef.of("plains").displayName("Plains"));
    g.caves.enabled = false;
  }

  private static void overworld(WorldGen g) {
    NoiseConfig n = g.noise;
    n.shape = TerrainShape.SURFACE;
    n.baseHeight = 68;
    n.amplitude = 40;
    n.layers(
        NoiseLayer.of(NoiseType.PERLIN, 0.004, 1.0).octaves(3).seedOffset(1),
        NoiseLayer.of(NoiseType.PERLIN, 0.015, 0.35).octaves(4).seedOffset(2));
    n.layers.get(1).op = NoiseOp.ADD;
    g.surface.stoneBlock = Blocks.STONE;
    g.surface.deepBlock(Blocks.DEEPSLATE, 0);
    g.surface.underwaterBlock = Blocks.SAND;
    g.fluids.seaLevel = 63;

    BiomeConfig b = g.biomes;
    b.add(
        BiomeDef.of("plains")
            .displayName("Plains")
            .temperature(0.8)
            .downfall(0.4)
            .temperatureRange(-0.3, 0.5)
            .humidityRange(-0.4, 0.3)
            .visualBiome("minecraft:plains"));
    b.add(
        BiomeDef.of("forest")
            .displayName("Forest")
            .temperature(0.7)
            .downfall(0.8)
            .temperatureRange(-0.3, 0.5)
            .humidityRange(0.3, 1.0)
            .visualBiome("minecraft:forest"));
    b.add(
        BiomeDef.of("desert")
            .displayName("Desert")
            .temperature(2.0)
            .downfall(0.0)
            .precipitation(Precipitation.NONE)
            .temperatureRange(0.5, 1.0)
            .humidityRange(-1.0, -0.2)
            .visualBiome("minecraft:desert")
            .surface(new SurfaceConfig().topBlock(Blocks.SAND).fillerBlock(Blocks.SANDSTONE)));
    b.add(
        BiomeDef.of("taiga")
            .displayName("Taiga")
            .temperature(0.25)
            .downfall(0.8)
            .temperatureRange(-0.75, -0.3)
            .humidityRange(-0.2, 1.0)
            .visualBiome("minecraft:taiga")
            .surface(new SurfaceConfig().topBlock(Blocks.PODZOL).fillerBlock(Blocks.DIRT)));
    b.add(
        BiomeDef.of("snowy_plains")
            .displayName("Snowy Plains")
            .temperature(0.0)
            .downfall(0.5)
            .precipitation(Precipitation.SNOW)
            .temperatureRange(-1.0, -0.75)
            .visualBiome("minecraft:snowy_plains")
            .surface(new SurfaceConfig().topBlock(Blocks.SNOW_BLOCK).fillerBlock(Blocks.DIRT)));

    g.features.addTrees().addVegetation().addOres().addLakes().addSprings();
    g.structures.addVanillaStructures();
  }

  private static void nether(WorldGen g) {
    NoiseConfig n = g.noise;
    n.shape = TerrainShape.CAVERN;
    n.baseHeight = 0;
    n.amplitude = 1.0;
    n.floorHeight = 32;
    n.ceilingDepth = 32;
    n.layers(NoiseLayer.of(NoiseType.PERLIN, 0.015, 1.0).octaves(4).yScale(1.4).seedOffset(3));
    g.surface.stoneBlock = Blocks.NETHERRACK;
    g.surface.topBlock = Blocks.NETHERRACK;
    g.surface.fillerBlock = Blocks.NETHERRACK;
    g.surface.underwaterBlock = null;
    g.surface.depth = 3;
    g.surface.bedrockFloor = true;
    g.surface.bedrockCeiling = true;
    g.fluids.seaFluid = Blocks.LAVA;
    g.fluids.seaLevel = 32;
    g.fluids.deepFluidLevel = -1000;
    g.caves.enabled = false;

    BiomeConfig b = g.biomes;
    b.add(
        BiomeDef.of("nether_wastes")
            .displayName("Nether Wastes")
            .temperature(2.0)
            .downfall(0.0)
            .precipitation(Precipitation.NONE)
            .colors(null, 3344392, null, null)
            .temperatureRange(0.0, 1.0)
            .humidityRange(-1.0, 0.0)
            .visualBiome("minecraft:nether_wastes"));
    b.add(
        BiomeDef.of("soul_sand_valley")
            .displayName("Soul Sand Valley")
            .temperature(2.0)
            .downfall(0.0)
            .precipitation(Precipitation.NONE)
            .colors(null, 1787717, null, null)
            .temperatureRange(-1.0, 0.0)
            .humidityRange(-1.0, 0.0)
            .visualBiome("minecraft:soul_sand_valley")
            .surface(new SurfaceConfig().topBlock(Blocks.SOUL_SAND).fillerBlock(Blocks.SOUL_SOIL)));
    b.add(
        BiomeDef.of("crimson_forest")
            .displayName("Crimson Forest")
            .temperature(2.0)
            .downfall(0.0)
            .precipitation(Precipitation.NONE)
            .colors(null, 3343107, null, null)
            .temperatureRange(0.0, 1.0)
            .humidityRange(0.0, 1.0)
            .visualBiome("minecraft:crimson_forest")
            .surface(
                new SurfaceConfig()
                    .topBlock(Blocks.CRIMSON_NYLIUM)
                    .fillerBlock(Blocks.NETHERRACK)));
    b.add(
        BiomeDef.of("basalt_deltas")
            .displayName("Basalt Deltas")
            .temperature(2.0)
            .downfall(0.0)
            .precipitation(Precipitation.NONE)
            .colors(null, 6840176, null, null)
            .temperatureRange(-1.0, 0.0)
            .humidityRange(0.0, 1.0)
            .visualBiome("minecraft:basalt_deltas")
            .surface(new SurfaceConfig().topBlock(Blocks.BASALT).fillerBlock(Blocks.BLACKSTONE)));
    g.features.addOres();
    g.structures.addVanillaStructures();
  }

  private static void end(WorldGen g) {
    NoiseConfig n = g.noise;
    n.shape = TerrainShape.ISLANDS;
    n.islandThreshold = 0.12;
    n.islandCenterY = 64;
    n.islandThickness = 28;
    n.layers(NoiseLayer.of(NoiseType.SIMPLEX, 0.006, 1.0).octaves(3).seedOffset(4));
    g.surface.stoneBlock = Blocks.END_STONE;
    g.surface.topBlock = Blocks.END_STONE;
    g.surface.fillerBlock = Blocks.END_STONE;
    g.surface.underwaterBlock = null;
    g.surface.bedrockFloor = false;
    g.fluids.seaLevel = 0;
    g.fluids.deepFluidLevel = -1000;
    g.caves.enabled = false;
    g.biomes.add(
        BiomeDef.of("the_end")
            .displayName("The End")
            .temperature(0.5)
            .downfall(0.5)
            .precipitation(Precipitation.NONE)
            .colors(0, 10518688, null, null)
            .visualBiome("minecraft:the_end")
            .surface(new SurfaceConfig().topBlock(Blocks.END_STONE).fillerBlock(Blocks.END_STONE)));
    g.structures.addVanillaStructures();
  }
}
