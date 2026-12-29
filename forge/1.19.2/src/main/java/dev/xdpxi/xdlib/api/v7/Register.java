package dev.xdpxi.xdlib.api.v7;

import static dev.xdpxi.xdlib.Common.log;

import dev.xdpxi.xdlib.Constants;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Material;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegisterEvent;

/**
 * Utility class for registering blocks, items, and armor materials in Minecraft.
 *
 * <p>Forge owns its registries. Objects are created at once, but they are added to the game when
 * Forge fires {@link RegisterEvent}. Call the register methods during mod construction, before that
 * event. A later call throws {@link IllegalStateException}.
 */
public final class Register {

  private static Block test_block;
  private static Item test_item;
  private static ArmorMaterial test_material;

  private static final Map<ResourceLocation, Block> PENDING_BLOCKS = new LinkedHashMap<>();
  private static final Map<ResourceLocation, Item> PENDING_ITEMS = new LinkedHashMap<>();
  private static boolean registryOpen = true;

  private Register() {
    throw new UnsupportedOperationException(
        "Register is a utility class and cannot be instantiated.");
  }

  /**
   * Hooks the register event on the mod event bus, then registers and tests a block, an item, and
   * an armor material. Logs the results of each registration attempt.
   *
   * @param modBus the mod event bus of the mod that calls this method
   */
  public static void init(IEventBus modBus) {
    modBus.addListener(Register::onRegister);

    try {
      test_block =
          registerBlock(
              Block::new,
              BlockBehaviour.Properties.of(Material.STONE).sound(SoundType.STONE),
              "test_block",
              Constants.MOD_ID);
      log.info("Test block registered");
    } catch (Exception e) {
      log.error("Failed block register", e);
    }

    try {
      test_item = registerItem(Item::new, new Item.Properties(), "test_item", Constants.MOD_ID);
      log.info("Test item registered");
    } catch (Exception e) {
      log.error("Failed item register", e);
    }

    try {
      test_material =
          registerMaterial(
              "test_material",
              Map.of(
                  EquipmentSlot.HEAD,
                  3,
                  EquipmentSlot.CHEST,
                  8,
                  EquipmentSlot.LEGS,
                  6,
                  EquipmentSlot.FEET,
                  3),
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

  private static void onRegister(RegisterEvent event) {
    event.register(
        ForgeRegistries.Keys.BLOCKS,
        helper -> PENDING_BLOCKS.forEach((id, block) -> helper.register(id, block)));
    event.register(
        ForgeRegistries.Keys.ITEMS,
        helper -> PENDING_ITEMS.forEach((id, item) -> helper.register(id, item)));
    if (event.getRegistryKey().equals(ForgeRegistries.Keys.ITEMS)) {
      registryOpen = false;
    }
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
   * @return The registered block.
   */
  public static Block registerBlock(
      Function<BlockBehaviour.Properties, Block> blockFactory,
      BlockBehaviour.Properties properties,
      String itemId,
      String modId) {
    ResourceLocation id = new ResourceLocation(modId, itemId);
    requireOpen(id);

    Block block = blockFactory.apply(properties);
    PENDING_BLOCKS.put(id, block);
    PENDING_ITEMS.put(id, new BlockItem(block, new Item.Properties()));

    return block;
  }

  /**
   * Queues an item for registration.
   *
   * @param itemFactory A factory function to create an item.
   * @param properties The properties for the item.
   * @param itemId The unique item ID.
   * @param modId The mod ID.
   * @return The registered item.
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
   * Registers an armor material in the game.
   *
   * <p>ArmorMaterial is a plain interface rather than a registry entry, so instances are simply
   * constructed and referenced directly by ArmorItem.
   *
   * @param id The ID of the armor material (used as the texture name).
   * @param defensePoints A map specifying the defense points for each armor type.
   * @param enchantability The enchantability of the armor material.
   * @param equipSound The sound event to play when the armor is equipped.
   * @param repairIngredientSupplier A supplier for the ingredient used to repair the armor.
   * @param toughness The toughness of the armor material.
   * @param knockbackResistance The knockback resistance provided by the armor material.
   * @param modId The mod ID under which to register the material.
   * @return The registered armor material.
   */
  public static ArmorMaterial registerMaterial(
      String id,
      Map<EquipmentSlot, Integer> defensePoints,
      int enchantability,
      SoundEvent equipSound,
      Supplier<Ingredient> repairIngredientSupplier,
      float toughness,
      float knockbackResistance,
      String modId) {
    return new ArmorMaterial() {
      @Override
      public int getDurabilityForSlot(EquipmentSlot type) {
        return 25;
      }

      @Override
      public int getDefenseForSlot(EquipmentSlot type) {
        return defensePoints.getOrDefault(type, 0);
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
