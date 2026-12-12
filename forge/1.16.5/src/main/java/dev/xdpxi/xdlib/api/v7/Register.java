package dev.xdpxi.xdlib.api.v7;

import static dev.xdpxi.xdlib.Common.log;

import dev.xdpxi.xdlib.Constants;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.SoundEvents;
import net.minecraft.inventory.EquipmentSlotType;
import net.minecraft.item.IArmorMaterial;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.Item;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.material.Material;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.eventbus.api.IEventBus;

/**
 * Utility class for registering blocks, items, and armor materials in Minecraft.
 *
 * <p>Forge owns its registries. Objects are created at once, but they are added to the game when
 * Forge fires {@link RegistryEvent.Register}. Call the register methods during mod construction,
 * before that event. A later call throws {@link IllegalStateException}.
 */
public final class Register {

  private static Block test_block;
  private static Item test_item;
  private static IArmorMaterial test_material;

  private static final Map<ResourceLocation, Block> PENDING_BLOCKS = new LinkedHashMap<>();
  private static final Map<ResourceLocation, Item> PENDING_ITEMS = new LinkedHashMap<>();
  private static boolean registryOpen = true;

  private Register() {
    throw new UnsupportedOperationException(
        "Register is a utility class and cannot be instantiated.");
  }

  /**
   * Hooks the register events on the mod event bus, then registers and tests a block, an item, and
   * an armor material. Logs the results of each registration attempt.
   *
   * @param modBus the mod event bus of the mod that calls this method
   */
  public static void init(IEventBus modBus) {
    modBus.addGenericListener(Block.class, Register::onRegisterBlocks);
    modBus.addGenericListener(Item.class, Register::onRegisterItems);

    try {
      test_block =
          registerBlock(
              Block::new,
              AbstractBlock.Properties.of(Material.STONE).sound(SoundType.STONE),
              "test_block",
              Constants.MOD_ID);
      log.info("Test block registered");
    } catch (Exception e) {
      log.error("Failed block register", e);
    }

    try {
      test_item =
          registerItem(
              Item::new,
              new Item.Properties().tab(ItemGroup.TAB_MISC),
              "test_item",
              Constants.MOD_ID);
      log.info("Test item registered");
    } catch (Exception e) {
      log.error("Failed item register", e);
    }

    try {
      Map<EquipmentSlotType, Integer> defense = new java.util.EnumMap<>(EquipmentSlotType.class);
      defense.put(EquipmentSlotType.HEAD, 3);
      defense.put(EquipmentSlotType.CHEST, 8);
      defense.put(EquipmentSlotType.LEGS, 6);
      defense.put(EquipmentSlotType.FEET, 3);
      test_material =
          registerMaterial(
              "test_material",
              defense,
              5,
              SoundEvents.ARMOR_EQUIP_LEATHER,
              () -> Ingredient.of(test_item),
              0.0F,
              0.0F,
              Constants.MOD_ID);
      log.info("Armor material registered");
    } catch (Exception e) {
      log.error("Failed armor material register", e);
    }
  }

  private static void onRegisterBlocks(RegistryEvent.Register<Block> event) {
    for (Map.Entry<ResourceLocation, Block> entry : PENDING_BLOCKS.entrySet()) {
      event.getRegistry().register(entry.getValue().setRegistryName(entry.getKey()));
    }
  }

  private static void onRegisterItems(RegistryEvent.Register<Item> event) {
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
              + " after the Forge register event. Register during mod construction.");
    }
  }

  /**
   * Queues a block and its block item for registration.
   *
   * @param blockFactory The function to create the block.
   * @param properties The block properties.
   * @param itemId The item ID.
   * @param modId The mod ID.
   * @return The block.
   */
  public static Block registerBlock(
      Function<AbstractBlock.Properties, Block> blockFactory,
      AbstractBlock.Properties properties,
      String itemId,
      String modId) {
    ResourceLocation id = new ResourceLocation(modId, itemId);
    requireOpen(id);

    Block block = blockFactory.apply(properties);
    PENDING_BLOCKS.put(id, block);
    PENDING_ITEMS.put(id, new BlockItem(block, new Item.Properties().tab(ItemGroup.TAB_BUILDING_BLOCKS)));

    return block;
  }

  /**
   * Queues an item for registration.
   *
   * @param itemFactory A factory function to create an item.
   * @param properties The properties for the item.
   * @param itemId The unique item ID.
   * @param modId The mod ID.
   * @return The item.
   */
  public static Item registerItem(
      Function<Item.Properties, Item> itemFactory,
      Item.Properties properties,
      String itemId,
      String modId) {
    ResourceLocation id = new ResourceLocation(modId, itemId);
    requireOpen(id);
    Item item = itemFactory.apply(properties);
    PENDING_ITEMS.put(id, item);

    return item;
  }

  /**
   * Creates an armor material.
   *
   * <p>IArmorMaterial is a plain interface rather than a registry entry, so instances are simply
   * constructed and referenced directly by ArmorItem.
   *
   * @param id The ID of the armor material (used as the texture name).
   * @param defensePoints A map specifying the defense points for each armor slot.
   * @param enchantability The enchantability of the armor material.
   * @param equipSound The sound event to play when the armor is equipped.
   * @param repairIngredientSupplier A supplier for the ingredient used to repair the armor.
   * @param toughness The toughness of the armor material.
   * @param knockbackResistance The knockback resistance provided by the armor material.
   * @param modId The mod ID under which to register the material.
   * @return The armor material.
   */
  public static IArmorMaterial registerMaterial(
      String id,
      Map<EquipmentSlotType, Integer> defensePoints,
      int enchantability,
      SoundEvent equipSound,
      Supplier<Ingredient> repairIngredientSupplier,
      float toughness,
      float knockbackResistance,
      String modId) {
    return new IArmorMaterial() {
      @Override
      public int getDurabilityForSlot(EquipmentSlotType slot) {
        return 25;
      }

      @Override
      public int getDefenseForSlot(EquipmentSlotType slot) {
        Integer points = defensePoints.get(slot);
        return points == null ? 0 : points;
      }

      @Override
      public int getEnchantmentValue() {
        return enchantability;
      }

      @Override
      public SoundEvent getEquipSound() {
        return equipSound;
      }

      @Override
      public Ingredient getRepairIngredient() {
        return repairIngredientSupplier.get();
      }

      @Override
      public String getName() {
        return modId + ":" + id;
      }

      @Override
      public float getToughness() {
        return toughness;
      }

      @Override
      public float getKnockbackResistance() {
        return knockbackResistance;
      }
    };
  }
}
