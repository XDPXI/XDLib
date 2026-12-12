package dev.xdpxi.xdlib.api.v7.gui.backend;

import dev.xdpxi.xdlib.api.v7.config.ConfigRegistry;
import dev.xdpxi.xdlib.api.v7.config.ConfigScreen;
import java.util.function.BiFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraftforge.fml.ExtensionPoint;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.ModList;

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
    if (container.getCustomExtension(ExtensionPoint.CONFIGGUIFACTORY).isPresent()) {
      return;
    }
    String title = container.getModInfo().getDisplayName();
    BiFunction<Minecraft, Screen, Screen> factory =
        (minecraft, parent) -> (Screen) ConfigScreen.createNative(modId, title, parent);
    container.registerExtensionPoint(ExtensionPoint.CONFIGGUIFACTORY, () -> factory);
  }
}
