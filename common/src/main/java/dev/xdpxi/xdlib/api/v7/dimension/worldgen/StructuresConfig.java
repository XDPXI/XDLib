package dev.xdpxi.xdlib.api.v7.dimension.worldgen;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Vanilla and custom structures of a dimension.
 *
 * <p>Vanilla structure spacing is global in Minecraft and cannot change per dimension. You choose
 * which vanilla structures may appear. Custom structures have their own spacing.
 */
public class StructuresConfig {
  /** Which vanilla set {@code addVanillaStructures()} uses. Set by the preset. */
  public WorldGenPreset style = WorldGenPreset.CUSTOM;

  /** Vanilla structure ids that may generate, such as {@code minecraft:village_plains}. */
  public List<String> vanilla = new ArrayList<>();

  /** Native backends: allow the platform's own structure generation. */
  public boolean vanillaEnabled = false;

  public List<StructureDef> custom = new ArrayList<>();

  public StructuresConfig() {}

  public StructuresConfig(WorldGenPreset style) {
    this.style = style;
  }

  /** Enables the standard vanilla structures for the preset style. */
  public StructuresConfig addVanillaStructures() {
    vanillaEnabled = true;
    String[] ids;
    switch (style) {
      case NETHER:
        ids =
            new String[] {
              "minecraft:fortress",
              "minecraft:bastion_remnant",
              "minecraft:ruined_portal_nether",
              "minecraft:nether_fossil"
            };
        break;
      case END:
        ids = new String[] {"minecraft:end_city"};
        break;
      case CUSTOM:
        ids = new String[] {};
        break;
      default:
        ids =
            new String[] {
              "minecraft:village_plains",
              "minecraft:village_desert",
              "minecraft:village_savanna",
              "minecraft:village_snowy",
              "minecraft:village_taiga",
              "minecraft:pillager_outpost",
              "minecraft:mineshaft",
              "minecraft:desert_pyramid",
              "minecraft:igloo",
              "minecraft:ruined_portal",
              "minecraft:shipwreck",
              "minecraft:swamp_hut",
              "minecraft:stronghold"
            };
    }
    for (String id : ids) if (!vanilla.contains(id)) vanilla.add(id);
    return this;
  }

  public StructuresConfig addVanillaStructure(String id) {
    vanillaEnabled = true;
    if (!vanilla.contains(id)) vanilla.add(id);
    return this;
  }

  public StructuresConfig removeVanillaStructure(String id) {
    vanilla.remove(id);
    return this;
  }

  /** Disables every vanilla structure. */
  public StructuresConfig noVanillaStructures() {
    vanilla.clear();
    vanillaEnabled = false;
    return this;
  }

  public StructuresConfig addCustomStructure(StructureDef s) {
    custom.add(s);
    return this;
  }

  public StructuresConfig addCustomStructure(String id, Consumer<StructureDef> c) {
    StructureDef s = StructureDef.of(id);
    c.accept(s);
    custom.add(s);
    return this;
  }
}
