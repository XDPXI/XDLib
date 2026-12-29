package dev.xdpxi.xdlib.api.v7;

import static dev.xdpxi.xdlib.Common.log;

import cpw.mods.fml.common.registry.GameRegistry;
import dev.xdpxi.xdlib.Constants;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraftforge.common.util.EnumHelper;

/**
 * Utility class for registering blocks, items, and armor materials in Minecraft.
 *
 * <p>Minecraft 1.7.10 registers an object at once with {@link GameRegistry}. Call these methods
 * during pre-initialization.
 */
public final class Register {

  private static Block test_block;
  private static Item test_item;
  private static ItemArmor.ArmorMaterial test_material;

  private Register() {
    throw new UnsupportedOperationException(
        "Register is a utility class and cannot be instantiated.");
  }

  /**
   * Registers and tests a block, an item, and an armor material. Logs the results of each
   * registration attempt.
   */
  public static void init() {
    try {
      test_block =
          registerBlock(
              material -> new Block(material) {}, Material.rock, "test_block", Constants.MOD_ID);
      log.info("Test block registered");
    } catch (Exception e) {
      log.error("Failed block register", e);
    }

    try {
      test_item = registerItem(Item::new, "test_item", Constants.MOD_ID);
      log.info("Test item registered");
    } catch (Exception e) {
      log.error("Failed item register", e);
    }

    try {
      test_material =
          registerMaterial(
              "test_material", new int[] {3, 8, 6, 3}, 5, () -> test_item, Constants.MOD_ID);
      log.info("Armor material registered");
    } catch (Exception e) {
      log.error("Failed armor material register", e);
    }
  }

  /**
   * Registers a block and its block item.
   *
   * @param blockFactory The function to create the block from its material.
   * @param material The block material. Minecraft 1.7.10 has no block properties object.
   * @param blockId The block ID.
   * @param modId The mod ID.
   * @return The registered block.
   */
  public static Block registerBlock(
      Function<Material, Block> blockFactory, Material material, String blockId, String modId) {
    Block block = blockFactory.apply(material);
    block.setBlockName(modId + "." + blockId);
    GameRegistry.registerBlock(block, blockId);
    return block;
  }

  /**
   * Registers an item.
   *
   * @param itemFactory A factory function to create an item.
   * @param itemId The unique item ID.
   * @param modId The mod ID.
   * @return The registered item.
   */
  public static Item registerItem(Supplier<Item> itemFactory, String itemId, String modId) {
    Item item = itemFactory.get();
    item.setUnlocalizedName(modId + "." + itemId);
    GameRegistry.registerItem(item, itemId);
    return item;
  }

  /**
   * Creates an armor material.
   *
   * <p>Minecraft 1.7.10 armor materials are an enum. Forge adds a new constant with {@link
   * EnumHelper}. The game has no equip sound, toughness or knockback resistance on armor materials.
   *
   * @param id The ID of the armor material (used as the name).
   * @param defensePoints The defense points as helmet, chest plate, leggings and boots.
   * @param enchantability The enchantability of the armor material.
   * @param repairItemSupplier A supplier for the item used to repair the armor, or {@code null}.
   * @param modId The mod ID under which to register the material.
   * @return The armor material.
   */
  public static ItemArmor.ArmorMaterial registerMaterial(
      String id,
      int[] defensePoints,
      int enchantability,
      Supplier<Item> repairItemSupplier,
      String modId) {
    if (defensePoints.length != 4) {
      throw new IllegalArgumentException(
          "defensePoints needs 4 values: helmet, chest plate, leggings, boots");
    }
    ItemArmor.ArmorMaterial material =
        EnumHelper.addArmorMaterial(modId + "_" + id, 25, defensePoints.clone(), enchantability);
    if (material == null) {
      throw new IllegalStateException("Could not add armor material " + modId + ":" + id);
    }
    Item repair = repairItemSupplier == null ? null : repairItemSupplier.get();
    if (repair != null) {
      material.customCraftingMaterial = repair;
    }
    return material;
  }
}
