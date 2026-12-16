package dev.xdpxi.xdlib.legacy;

import java.util.HashMap;
import java.util.Map;

/**
 * Maps the biome ids of the Dimensions API to biomes of Minecraft 1.7.10 and 1.12.2. Plain Java.
 * A biome that does not exist on the old version maps to the closest one, or to plains.
 */
public final class LegacyBiomes {
  private static final Map<String, String[]> TABLE = new HashMap<String, String[]>();

  // modern -> {1.12.2 registry name, 1.7.10 biomeName}
  private static void put(String modern, String n112, String n17) {
    TABLE.put(modern, new String[] {n112, n17});
  }

  static {
    put("plains", "plains", "Plains");
    put("meadow", "plains", "Plains");
    put("sunflower_plains", "mutated_plains", "Plains");
    put("forest", "forest", "Forest");
    put("birch_forest", "birch_forest", "Birch Forest");
    put("dark_forest", "roofed_forest", "Roofed Forest");
    put("taiga", "taiga", "Taiga");
    put("snowy_taiga", "taiga_cold", "Cold Taiga");
    put("snowy_plains", "ice_flats", "Ice Plains");
    put("desert", "desert", "Desert");
    put("savanna", "savanna", "Savanna");
    put("swamp", "swampland", "Swampland");
    put("jungle", "jungle", "Jungle");
    put("badlands", "mesa", "Mesa");
    put("river", "river", "River");
    put("ocean", "ocean", "Ocean");
    put("beach", "beaches", "Beach");
    put("stony_peaks", "extreme_hills", "Extreme Hills");
    put("windswept_hills", "extreme_hills", "Extreme Hills");
    put("mushroom_fields", "mushroom_island", "MushroomIsland");
    put("nether_wastes", "hell", "Hell");
    put("the_end", "sky", "Sky");
  }

  private LegacyBiomes() {}

  /** Registry name on Minecraft 1.12.2 (no namespace). */
  public static String name112(String modernId) {
    String[] row = TABLE.get(strip(modernId));
    return row != null ? row[0] : "plains";
  }

  /** {@code biomeName} on Minecraft 1.7.10. */
  public static String name17(String modernId) {
    String[] row = TABLE.get(strip(modernId));
    return row != null ? row[1] : "Plains";
  }

  private static String strip(String id) {
    return id != null && id.startsWith("minecraft:") ? id.substring("minecraft:".length()) : id;
  }
}
