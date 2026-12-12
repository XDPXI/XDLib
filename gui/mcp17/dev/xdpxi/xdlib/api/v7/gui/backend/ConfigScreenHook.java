package dev.xdpxi.xdlib.api.v7.gui.backend;

import com.google.common.collect.BiMap;
import cpw.mods.fml.client.FMLClientHandler;
import cpw.mods.fml.client.IModGuiFactory;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.ModContainer;
import dev.xdpxi.xdlib.Common;
import dev.xdpxi.xdlib.api.v7.config.ConfigRegistry;
import dev.xdpxi.xdlib.api.v7.config.ConfigScreen;
import java.lang.reflect.Field;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;

/**
 * Shows the XDLib config screen in the Forge mod list for every mod that loaded a config with
 * {@code ConfigManager}. A mod that registered its own config screen keeps it.
 *
 * <p>Minecraft 1.7.10 reads the config screen factory from the {@code @Mod} annotation of each mod.
 * A library cannot change the annotation of another mod, so this class adds the factory to the
 * map that FML keeps for the mod list.
 *
 * <p>The mod list creates the config screen from a class with a constructor that takes the parent
 * screen. All mods share {@link Redirect}. The factory stores the mod that is being opened just
 * before the mod list creates the screen, and {@link Redirect} opens the real screen.
 */
final class ConfigScreenHook {
  private static String openingModId;
  private static String openingTitle;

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
      ModContainer container = (ModContainer) Loader.instance().getIndexedModList().get(modId);
      if (container == null) {
        continue;
      }
      IModGuiFactory existing = factories.get(container);
      if (existing != null && existing.mainConfigGuiClass() != null) {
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
    public Class<? extends GuiScreen> mainConfigGuiClass() {
      openingModId = modId;
      openingTitle = title;
      return Redirect.class;
    }

    @Override
    public Set<RuntimeOptionCategoryElement> runtimeGuiCategories() {
      return null;
    }

    @Override
    public RuntimeOptionGuiHandler getHandlerFor(RuntimeOptionCategoryElement element) {
      return null;
    }
  }

  /** Opens the real config screen as soon as the mod list shows this screen. */
  public static final class Redirect extends GuiScreen {
    private final GuiScreen parent;
    private final String modId;
    private final String title;

    public Redirect(GuiScreen parent) {
      this.parent = parent;
      this.modId = openingModId;
      this.title = openingTitle;
    }

    @Override
    public void initGui() {
      GuiScreen target = (GuiScreen) ConfigScreen.createNative(modId, title, parent);
      mc.displayGuiScreen(target);
    }
  }
}
