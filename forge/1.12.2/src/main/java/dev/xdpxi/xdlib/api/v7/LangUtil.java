package dev.xdpxi.xdlib.api.v7;

import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.Language;
import net.minecraft.client.resources.LanguageManager;

/**
 * Utility class for managing Minecraft's language settings. Provides methods to get and set the
 * current language. Language codes use lower case, for example {@code "en_us"}.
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
    Minecraft client = Minecraft.getMinecraft();
    Language current = client.getLanguageManager().getCurrentLanguage();
    return current == null ? "en_us" : current.getLanguageCode().toLowerCase(Locale.ROOT);
  }

  /**
   * Sets the Minecraft language to the specified language code. If the new language is different
   * from the current one, game resources are reloaded.
   *
   * @param lang The language code to set (e.g., {@code "en_us"} for English).
   */
  public static void setLang(String lang) {
    Minecraft client = Minecraft.getMinecraft();
    if (getLang().equalsIgnoreCase(lang)) {
      return;
    }

    LanguageManager languageManager = client.getLanguageManager();
    for (Language language : languageManager.getLanguages()) {
      if (language.getLanguageCode().equalsIgnoreCase(lang)) {
        languageManager.setCurrentLanguage(language);
        client.gameSettings.language = language.getLanguageCode();
        client.gameSettings.saveOptions();
        client.refreshResources();
        return;
      }
    }
  }
}
