package dev.xdpxi.xdlib.api.v7.gui.backend;

import dev.xdpxi.xdlib.api.v7.config.ConfigRegistry;
import dev.xdpxi.xdlib.api.v7.config.ConfigScreen;
import dev.xdpxi.xdlib.Common;
import java.lang.reflect.Field;
import java.util.Collections;
import java.util.Set;
import com.google.common.collect.BiMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraftforge.fml.client.FMLClientHandler;
import net.minecraftforge.fml.client.IModGuiFactory;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModContainer;

/**
 * Shows the XDLib config screen in the Forge mod list for every mod that loaded a config with
 * {@code ConfigManager}. A mod that registered its own config screen keeps it.
 *
 * <p>Minecraft 1.12.2 reads the config screen factory from the {@code @Mod} annotation of each mod.
 * A library cannot change the annotation of another mod, so this class adds the factory to the
 * map that FML keeps for the mod list.
 */
final class ConfigScreenHook {
  private ConfigScreenHook() {}

  /** Registers a config screen factory for each mod that has a config. */
  @SuppressWarnings("unchecked")
  static void registerAll() {
    BiMap<ModContainer, IModGuiFactory> factories;
    try {
      Field field = FMLClientHandler.class.getDeclaredField("guiFactories");
      field.setAccessible(true);
      factories = (BiMap<ModContainer, IModGuiFactory>) field.get(FMLClientHandler.instance());
    } catch (ReflectiveOperationException | RuntimeException e) {
      Common.log.error("[XDLib] - Could not add config screens to the mod list", e);
      return;
    }
    for (String modId : ConfigRegistry.modIds()) {
      if (!ConfigScreen.hasConfig(modId)) {
        continue;
      }
      ModContainer container = Loader.instance().getIndexedModList().get(modId);
      if (container == null) {
        continue;
      }
      IModGuiFactory existing = factories.get(container);
      if (existing != null && existing.hasConfigGui()) {
        continue;
      }
      factories.forcePut(container, new Factory(modId, container.getName()));
    }
  }

  private static final class Factory implements IModGuiFactory {
    private final String modId;
    private final String title;

    Factory(String modId, String title) {
      this.modId = modId;
      this.title = title;
    }

    @Override
    public void initialize(Minecraft minecraftInstance) {}

    @Override
    public boolean hasConfigGui() {
      return true;
    }

    @Override
    public GuiScreen createConfigGui(GuiScreen parentScreen) {
      return (GuiScreen) ConfigScreen.createNative(modId, title, parentScreen);
    }

    @Override
    public Set<RuntimeOptionCategoryElement> runtimeGuiCategories() {
      return Collections.emptySet();
    }
  }
}
