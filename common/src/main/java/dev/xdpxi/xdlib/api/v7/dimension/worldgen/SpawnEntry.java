package dev.xdpxi.xdlib.api.v7.dimension.worldgen;

/** A mob that spawns in a biome. Datapack backends only. */
public class SpawnEntry {
  /**
   * One of monster, creature, ambient, water_creature, water_ambient, underground_water_creature,
   * axolotls, misc.
   */
  public String category = "monster";

  public String entity = "minecraft:zombie";
  public int weight = 10;
  public int minGroup = 1;
  public int maxGroup = 4;

  public SpawnEntry() {}

  public SpawnEntry(String category, String entity, int weight, int minGroup, int maxGroup) {
    this.category = category;
    this.entity = entity;
    this.weight = weight;
    this.minGroup = minGroup;
    this.maxGroup = maxGroup;
  }
}
