package dev.xdpxi.xdlib.gradle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

class CatalogTest {
  private static final Path ROOT = Path.of(System.getProperty("xdlib.root"));

  /** Every module of the repository has a catalog entry, and the reverse. */
  @Test
  void catalogMatchesModules() throws IOException {
    Set<String> modules = new HashSet<>();
    for (String loader : new String[] {"fabric", "forge", "neoforge"}) {
      try (var folders = Files.list(ROOT.resolve(loader))) {
        folders
            .filter(f -> Files.exists(f.resolve("build.gradle")))
            .map(f -> f.getFileName().toString())
            .filter(name -> Character.isDigit(name.charAt(0)))
            .forEach(name -> modules.add(loader + "-" + name));
      }
    }
    modules.addAll(Set.of("bukkit", "bungeecord", "velocity"));
    Set<String> catalog = new HashSet<>();
    Catalog.all().forEach(t -> catalog.add(t.id()));
    assertEquals(modules, catalog);
  }

  /** Dependency updates in the modules must also go into the catalog. */
  @Test
  void versionsMatchModuleBuildScripts() throws IOException {
    for (Target target : Catalog.all()) {
      String path =
          target.loader().isPlugin()
              ? target.loader().id()
              : target.loader().id() + "/" + target.minecraft();
      String script = Files.readString(ROOT.resolve(path).resolve("build.gradle"));
      String id = target.id();
      switch (target.toolchain()) {
        case LOOM, LOOM_REMAP -> {
          assertTrue(script.contains("fabric-api:" + target.fabricApi() + "\""), id);
          assertTrue(script.contains("fabric-loader:" + target.platformVersion() + "\""), id);
          if (!target.mappings().isEmpty()) {
            assertTrue(script.contains("yarn:" + target.mappings() + ":v2"), id);
          }
        }
        case NEOFORGE ->
            assertTrue(script.contains("version = \"" + target.platformVersion() + "\""), id);
        case LEGACY_FORGE ->
            assertTrue(
                script.contains(target.minecraft() + "-" + target.platformVersion()), id);
        case FORGE_GRADLE5 ->
            assertTrue(
                script.contains(
                    "forge:" + target.minecraft() + "-" + target.platformVersion()),
                id);
        case RETROFUTURA ->
            assertTrue(script.contains("mcVersion = \"" + target.minecraft() + "\""), id);
        default -> assertTrue(script.contains("api:" + target.platformVersion() + "\""), id);
      }
      Matcher java = Pattern.compile("JavaLanguageVersion.of\\((\\d+)\\)").matcher(script);
      if (java.find()) {
        assertEquals(Integer.parseInt(java.group(1)), target.java(), id);
      }
    }
  }

  @Test
  void taskNames() {
    assertEquals("buildModForge1710", Catalog.find(Loader.FORGE, "1.7.10").buildTaskName());
    assertEquals("buildModNeoForge1211", Catalog.find(Loader.NEOFORGE, "1.21.1").buildTaskName());
    assertEquals("buildModBukkit", Catalog.of(Loader.BUKKIT).get(0).buildTaskName());
    Set<String> names = new HashSet<>();
    Catalog.all().forEach(t -> assertTrue(names.add(t.buildTaskName()), t.id()));
  }

  @Test
  void unsupportedVersionExplainsChoices() {
    var error =
        assertThrows(IllegalArgumentException.class, () -> Catalog.find(Loader.FORGE, "1.8.9"));
    assertTrue(error.getMessage().contains("1.7.10, 1.12.2"), error.getMessage());
    var alias =
        assertThrows(IllegalArgumentException.class, () -> Catalog.find(Loader.NEOFORGE, "1.21"));
    assertTrue(alias.getMessage().contains("neoforge(\"1.21.1\")"), alias.getMessage());
  }
}
