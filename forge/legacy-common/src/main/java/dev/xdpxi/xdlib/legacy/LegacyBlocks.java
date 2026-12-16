package dev.xdpxi.xdlib.legacy;

import java.util.HashMap;
import java.util.Map;

/**
 * Translates the block ids of the Dimensions API (Minecraft 1.13 and later names such as {@code
 * minecraft:grass_block}) to the registry name and metadata of Minecraft 1.7.10 and 1.12.2. Plain
 * Java, no Minecraft types. A block that does not exist on the old version maps to the nearest
 * block that does, or to stone, and {@link Entry#approximate} is true so the caller can log it.
 */
public final class LegacyBlocks {
  /** A legacy block: registry name without namespace, and metadata. */
  public static final class Entry {
    public final String name;
    public final int meta;
    public final boolean approximate;

    Entry(String name, int meta, boolean approximate) {
      this.name = name;
      this.meta = meta;
      this.approximate = approximate;
    }
  }

  private static final Map<String, String[]> TABLE = new HashMap<String, String[]>();

  // modern name -> {name on 1.12.2, meta on 1.12.2, name on 1.7.10, meta on 1.7.10, exact on 1.12.2, exact on 1.7.10}
  private static void put(String modern, String n112, int m112, String n17, int m17, boolean exact112, boolean exact17) {
    TABLE.put(
        modern,
        new String[] {n112, String.valueOf(m112), n17, String.valueOf(m17), String.valueOf(exact112), String.valueOf(exact17)});
  }

  private static void same(String modern, String name, int meta) {
    put(modern, name, meta, name, meta, true, true);
  }

  static {
    same("air", "air", 0);
    same("cave_air", "air", 0);
    same("void_air", "air", 0);
    same("stone", "stone", 0);
    put("deepslate", "stone", 0, "stone", 0, false, false);
    same("grass_block", "grass", 0);
    same("dirt", "dirt", 0);
    same("coarse_dirt", "dirt", 1);
    same("podzol", "dirt", 2);
    same("rooted_dirt", "dirt", 0);
    same("sand", "sand", 0);
    same("red_sand", "sand", 1);
    same("sandstone", "sandstone", 0);
    same("gravel", "gravel", 0);
    same("clay", "clay", 0);
    same("snow_block", "snow", 0);
    same("ice", "ice", 0);
    same("packed_ice", "packed_ice", 0);
    same("mycelium", "mycelium", 0);
    same("netherrack", "netherrack", 0);
    put("basalt", "netherrack", 0, "netherrack", 0, false, false);
    put("blackstone", "netherrack", 0, "netherrack", 0, false, false);
    same("soul_sand", "soul_sand", 0);
    put("soul_soil", "soul_sand", 0, "soul_sand", 0, false, false);
    put("crimson_nylium", "netherrack", 0, "netherrack", 0, false, false);
    put("warped_nylium", "netherrack", 0, "netherrack", 0, false, false);
    same("end_stone", "end_stone", 0);
    same("obsidian", "obsidian", 0);
    same("bedrock", "bedrock", 0);
    put("amethyst_block", "concrete", 10, "stained_hardened_clay", 10, false, false);
    put("calcite", "quartz_block", 0, "quartz_block", 0, false, false);
    put("tuff", "stone", 0, "stone", 0, false, false);
    put("andesite", "stone", 5, "stone", 0, true, false);
    put("diorite", "stone", 3, "stone", 0, true, false);
    put("granite", "stone", 1, "stone", 0, true, false);
    same("terracotta", "hardened_clay", 0);
    same("water", "water", 0);
    same("lava", "lava", 0);
    same("oak_log", "log", 0);
    same("spruce_log", "log", 1);
    same("birch_log", "log", 2);
    put("dark_oak_log", "log2", 1, "log", 0, true, false);
    same("oak_leaves", "leaves", 0);
    same("spruce_leaves", "leaves", 1);
    same("birch_leaves", "leaves", 2);
    put("dark_oak_leaves", "leaves2", 1, "leaves", 0, true, false);
    same("short_grass", "tallgrass", 1);
    same("dandelion", "yellow_flower", 0);
    same("poppy", "red_flower", 0);
    same("oak_sapling", "sapling", 0);
    same("coal_ore", "coal_ore", 0);
    same("iron_ore", "iron_ore", 0);
    put("copper_ore", "iron_ore", 0, "iron_ore", 0, false, false);
    same("gold_ore", "gold_ore", 0);
    same("redstone_ore", "redstone_ore", 0);
    same("lapis_ore", "lapis_ore", 0);
    same("diamond_ore", "diamond_ore", 0);
    same("emerald_ore", "emerald_ore", 0);
    put("deepslate_coal_ore", "coal_ore", 0, "coal_ore", 0, false, false);
    put("deepslate_iron_ore", "iron_ore", 0, "iron_ore", 0, false, false);
    put("deepslate_copper_ore", "iron_ore", 0, "iron_ore", 0, false, false);
    put("deepslate_gold_ore", "gold_ore", 0, "gold_ore", 0, false, false);
    put("deepslate_redstone_ore", "redstone_ore", 0, "redstone_ore", 0, false, false);
    put("deepslate_lapis_ore", "lapis_ore", 0, "lapis_ore", 0, false, false);
    put("deepslate_diamond_ore", "diamond_ore", 0, "diamond_ore", 0, false, false);
    same("nether_quartz_ore", "quartz_ore", 0);
    put("nether_gold_ore", "quartz_ore", 0, "quartz_ore", 0, false, false);
    put("ancient_debris", "quartz_ore", 0, "quartz_ore", 0, false, false);
    same("glowstone", "glowstone", 0);
    put("magma_block", "magma", 0, "netherrack", 0, true, false);
    same("moss_block", "grass", 0);
  }

  private static final Map<String, String> REVERSE_112 = new HashMap<String, String>();
  private static final Map<String, String> REVERSE_17 = new HashMap<String, String>();

  static {
    for (Map.Entry<String, String[]> e : TABLE.entrySet()) {
      String[] r = e.getValue();
      if (Boolean.parseBoolean(r[4]) && !REVERSE_112.containsKey(r[0] + "#" + r[1]))
        REVERSE_112.put(r[0] + "#" + r[1], "minecraft:" + e.getKey());
      if (Boolean.parseBoolean(r[5]) && !REVERSE_17.containsKey(r[2] + "#" + r[3]))
        REVERSE_17.put(r[2] + "#" + r[3], "minecraft:" + e.getKey());
    }
    // cave_air and void_air are not blocks on old versions: air is the only air.
    REVERSE_112.put("air#0", "minecraft:air");
    REVERSE_17.put("air#0", "minecraft:air");
  }

  private LegacyBlocks() {}

  /**
   * The reverse of {@link #resolve}: the API id of a block read from the old world, so feature
   * placement can compare it with ids such as {@code minecraft:grass_block}.
   *
   * @param legacyName registry name without namespace
   */
  public static String toModern(String legacyName, int meta, boolean v1710) {
    Map<String, String> rev = v1710 ? REVERSE_17 : REVERSE_112;
    int m = meta;
    if (legacyName.equals("log") || legacyName.equals("leaves") || legacyName.equals("log2") || legacyName.equals("leaves2"))
      m = meta & 3;
    else if (legacyName.equals("tallgrass")) m = 1;
    else if (legacyName.equals("sapling")) m = meta & 7;
    else if (legacyName.equals("water") || legacyName.equals("flowing_water")) {
      legacyName = "water";
      m = 0;
    } else if (legacyName.equals("lava") || legacyName.equals("flowing_lava")) {
      legacyName = "lava";
      m = 0;
    }
    String r = rev.get(legacyName + "#" + m);
    if (r == null) r = rev.get(legacyName + "#0");
    return r != null ? r : "minecraft:" + legacyName;
  }

  /**
   * Resolves a modern block id such as {@code minecraft:oak_log[axis=y]}.
   *
   * @param v1710 true for Minecraft 1.7.10, false for 1.12.2
   */
  public static Entry resolve(String id, boolean v1710) {
    String key = id;
    int bracket = key.indexOf('[');
    if (bracket >= 0) key = key.substring(0, bracket);
    if (key.startsWith("minecraft:")) key = key.substring("minecraft:".length());
    String[] row = TABLE.get(key);
    if (row != null) {
      if (v1710) return new Entry(row[2], Integer.parseInt(row[3]), !Boolean.parseBoolean(row[5]));
      return new Entry(row[0], Integer.parseInt(row[1]), !Boolean.parseBoolean(row[4]));
    }
    // Not in the table: the caller tries the name as it is, then stone.
    return new Entry(key, 0, true);
  }
}
