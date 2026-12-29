package dev.xdpxi.xdlib.api.v7;

import static dev.xdpxi.xdlib.Common.log;

import dev.xdpxi.xdlib.Constants;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.init.SoundEvents;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.common.util.EnumHelper;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Utility class for registering blocks, items, and armor materials in Minecraft.
 *
 * <p>Forge owns its registries. Objects are created at once, but they are added to the game when
 * Forge fires {@link RegistryEvent.Register}. Call the register methods during pre-initialization,
 * before that event. A later call throws {@link IllegalStateException}.
 */
@Mod.EventBusSubscriber(modid = Constants.MOD_ID)
public final class Register {

  private static Block test_block;
  private static Item test_item;
  private static ItemArmor.ArmorMaterial test_material;

  private static final Map<ResourceLocation, Block> PENDING_BLOCKS = new LinkedHashMap<>();
  private static final Map<ResourceLocation, Item> PENDING_ITEMS = new LinkedHashMap<>();
  private static boolean registryOpen = true;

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
              material -> new Block(material), Material.ROCK, "test_block", Constants.MOD_ID);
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
      Map<EntityEquipmentSlot, Integer> defense =
          new java.util.EnumMap<>(EntityEquipmentSlot.class);
      defense.put(EntityEquipmentSlot.HEAD, 3);
      defense.put(EntityEquipmentSlot.CHEST, 8);
      defense.put(EntityEquipmentSlot.LEGS, 6);
      defense.put(EntityEquipmentSlot.FEET, 3);
      test_material =
          registerMaterial(
              "test_material",
              defense,
              5,
              SoundEvents.ITEM_ARMOR_EQUIP_LEATHER,
              () -> new ItemStack(test_item),
              0.0F,
              0.0F,
              Constants.MOD_ID);
      log.info("Armor material registered");
    } catch (Exception e) {
      log.error("Failed armor material register", e);
    }
  }

  @SubscribeEvent
  public static void onRegisterBlocks(RegistryEvent.Register<Block> event) {
    for (Map.Entry<ResourceLocation, Block> entry : PENDING_BLOCKS.entrySet()) {
      event.getRegistry().register(entry.getValue().setRegistryName(entry.getKey()));
    }
  }

  @SubscribeEvent
  public static void onRegisterItems(RegistryEvent.Register<Item> event) {
    for (Map.Entry<ResourceLocation, Item> entry : PENDING_ITEMS.entrySet()) {
      event.getRegistry().register(entry.getValue().setRegistryName(entry.getKey()));
    }
    registryOpen = false;
  }

  private static void requireOpen(ResourceLocation id) {
    if (!registryOpen) {
      throw new IllegalStateException(
          "Cannot register "
              + id
              + " after the Forge register event. Register during pre-initialization.");
    }
  }

  /**
   * Queues a block and its block item for registration.
   *
   * @param blockFactory The function to create the block from its material.
   * @param material The block material. Minecraft 1.12.2 has no block properties object.
   * @param blockId The block ID.
   * @param modId The mod ID.
   * @return The block.
   */
  public static Block registerBlock(
      Function<Material, Block> blockFactory, Material material, String blockId, String modId) {
    ResourceLocation id = new ResourceLocation(modId, blockId);
    requireOpen(id);

    Block block = blockFactory.apply(material);
    block.setTranslationKey(modId + "." + blockId);
    PENDING_BLOCKS.put(id, block);
    PENDING_ITEMS.put(id, new ItemBlock(block));

    return block;
  }

  /**
   * Queues an item for registration.
   *
   * @param itemFactory A factory function to create an item.
   * @param itemId The unique item ID.
   * @param modId The mod ID.
   * @return The item.
   */
  public static Item registerItem(Supplier<Item> itemFactory, String itemId, String modId) {
    ResourceLocation id = new ResourceLocation(modId, itemId);
    requireOpen(id);

    Item item = itemFactory.get();
    item.setTranslationKey(modId + "." + itemId);
    PENDING_ITEMS.put(id, item);

    return item;
  }

  /**
   * Creates an armor material.
   *
   * <p>Minecraft 1.12.2 armor materials are an enum. Forge adds a new constant with {@link
   * EnumHelper}. The game has no knockback resistance on armor materials, so that value is ignored.
   *
   * @param id The ID of the armor material (used as the texture name).
   * @param defensePoints A map specifying the defense points for each armor slot.
   * @param enchantability The enchantability of the armor material.
   * @param equipSound The sound event to play when the armor is equipped.
   * @param repairItemSupplier A supplier for the item stack used to repair the armor.
   * @param toughness The toughness of the armor material.
   * @param knockbackResistance Ignored on this Minecraft version.
   * @param modId The mod ID under which to register the material.
   * @return The armor material.
   */
  public static ItemArmor.ArmorMaterial registerMaterial(
      String id,
      Map<EntityEquipmentSlot, Integer> defensePoints,
      int enchantability,
      SoundEvent equipSound,
      Supplier<ItemStack> repairItemSupplier,
      float toughness,
      float knockbackResistance,
      String modId) {
    // The array index is the slot index: boots, leggings, chest plate, helmet.
    int[] reduction = new int[4];
    for (Map.Entry<EntityEquipmentSlot, Integer> entry : defensePoints.entrySet()) {
      if (entry.getKey().getSlotType() == EntityEquipmentSlot.Type.ARMOR) {
        reduction[entry.getKey().getIndex()] = entry.getValue();
      }
    }
    ItemArmor.ArmorMaterial material =
        EnumHelper.addArmorMaterial(
            modId + "_" + id,
            modId + ":" + id,
            25,
            reduction,
            enchantability,
            equipSound,
            toughness);
    if (material == null) {
      throw new IllegalStateException("Could not add armor material " + modId + ":" + id);
    }
    material.setRepairItem(repairItemSupplier.get());
    return material;
  }
}
