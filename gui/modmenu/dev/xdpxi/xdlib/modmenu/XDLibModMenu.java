package dev.xdpxi.xdlib.modmenu;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import dev.xdpxi.xdlib.api.v7.config.ConfigRegistry;
import dev.xdpxi.xdlib.api.v7.config.ConfigScreen;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Shows a config screen in Mod Menu for every mod that loaded a config with {@code ConfigManager}.
 * The mod needs no code for it. The same file builds on every Minecraft version: it never names a
 * Minecraft class, because the factory type only carries the native screen as an opaque object.
 */
public class XDLibModMenu implements ModMenuApi {

  @Override
  public Map<String, ConfigScreenFactory<?>> getProvidedConfigScreenFactories() {
    Map<String, ConfigScreenFactory<?>> factories = new HashMap<>();
    for (String modId : ConfigRegistry.modIds()) {
      if (ConfigScreen.hasConfig(modId) && FabricLoader.getInstance().isModLoaded(modId)) {
        factories.put(modId, parent -> create(modId, parent));
      }
    }
    return factories;
  }

  @SuppressWarnings("unchecked")
  private static <S> S create(String modId, Object parent) {
    String title =
        FabricLoader.getInstance()
            .getModContainer(modId)
            .map(container -> container.getMetadata().getName())
            .orElse(modId);
    return (S) ConfigScreen.createNative(modId, title, parent);
  }
}
