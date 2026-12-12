package dev.xdpxi.xdlib.api.v7.gui.backend;

import dev.xdpxi.xdlib.api.v7.config.ConfigRegistry;
import dev.xdpxi.xdlib.api.v7.config.ConfigScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.client.ConfigScreenHandler;

/**
 * Shows the XDLib config screen in the Forge mod list for every mod that loaded a config with
 * {@code ConfigManager}. A mod that registered its own config screen keeps it.
 */
final class ConfigScreenHook {
  private ConfigScreenHook() {}

  /** Registers a config screen factory on the container of each mod that has a config. */
  static void registerAll() {
    for (String modId : ConfigRegistry.modIds()) {
      if (!ConfigScreen.hasConfig(modId)) {
        continue;
      }
      ModList.get().getModContainerById(modId).ifPresent(container -> register(modId, container));
    }
  }

  private static void register(String modId, ModContainer container) {
    if (container.getCustomExtension(ConfigScreenHandler.ConfigScreenFactory.class).isPresent()) {
      return;
    }
    String title = container.getModInfo().getDisplayName();
    container.registerExtensionPoint(
        ConfigScreenHandler.ConfigScreenFactory.class,
        () ->
            new ConfigScreenHandler.ConfigScreenFactory(
                (minecraft, parent) -> (Screen) ConfigScreen.createNative(modId, title, parent)));
  }
}
