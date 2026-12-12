package dev.xdpxi.xdlib.api.v7;

import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.Language;
import net.minecraft.client.resources.LanguageManager;

/**
 * Utility class for managing Minecraft's language settings. Provides methods to get and set the
 * current language.
 */
public final class LangUtil {

  private LangUtil() {
    throw new UnsupportedOperationException(
        "LangUtil is a utility class and cannot be instantiated.");
  }

  /**
   * Retrieves the current language code set in Minecraft.
   *
   * @return A string representing the current language code, or {@code "en_us"} if unavailable.
   */
  public static String getLang() {
    Minecraft client = Minecraft.getInstance();
    Language selected = client.getLanguageManager().getSelected();
    return selected == null ? "en_us" : selected.getCode();
  }

  /**
   * Sets the Minecraft language to the specified language code. If the new language is different
   * from the current one, game resources are reloaded.
   *
   * @param lang The language code to set (e.g., {@code "en_us"} for English).
   */
  public static void setLang(String lang) {
    Minecraft client = Minecraft.getInstance();

    LanguageManager languageManager = client.getLanguageManager();
    Language target = languageManager.getLanguage(lang);
    if (target != null && !Objects.equals(getLang(), lang)) {
      languageManager.setSelected(target);
      client.reloadResourcePacks();
    }
  }
}
