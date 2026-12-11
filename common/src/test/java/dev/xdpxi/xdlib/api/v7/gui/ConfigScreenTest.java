package dev.xdpxi.xdlib.api.v7.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.xdpxi.xdlib.api.v7.config.Comment;
import dev.xdpxi.xdlib.api.v7.config.Config;
import dev.xdpxi.xdlib.api.v7.config.ConfigData;
import dev.xdpxi.xdlib.api.v7.config.ConfigManager;
import dev.xdpxi.xdlib.api.v7.config.ConfigRegistry;
import dev.xdpxi.xdlib.api.v7.config.ConfigScreen;
import dev.xdpxi.xdlib.api.v7.config.Hidden;
import dev.xdpxi.xdlib.api.v7.config.Range;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ConfigScreenTest {
  @Config(name = "screentest")
  public static class Sample implements ConfigData {
    @Comment("Turns the thing on")
    public boolean enabled = false;

    @Range(min = 1, max = 10)
    public int level = 3;

    public String label = "hello";

    public List<String> tags = new ArrayList<>(List.of("a", "b"));

    @Hidden public int secret = 7;
  }

  private FakeBackend backend;

  @BeforeEach
  void install() {
    backend = new FakeBackend();
    Gui.setBackend(backend);
  }

  @AfterEach
  void uninstall() {
    Gui.setBackend(null);
  }

  private static GuiScrollPanel panel(GuiScreen screen) {
    for (GuiComponent c : screen.components()) {
      if (c instanceof GuiScrollPanel p) return p;
    }
    throw new AssertionError("no panel");
  }

  private static GuiButton button(GuiScreen screen, String text) {
    for (GuiComponent c : screen.components()) {
      if (c instanceof GuiButton b && b.text().plain().equals(text)) return b;
    }
    throw new AssertionError("no button " + text);
  }

  private static <T extends GuiComponent> List<T> controls(GuiScrollPanel p, Class<T> type) {
    List<T> list = new ArrayList<>();
    for (GuiComponent c : p.children()) {
      if (type.isInstance(c)) list.add(type.cast(c));
    }
    return list;
  }

  @Test
  void savesEditedValuesToObjectAndFile(@TempDir Path dir) throws IOException {
    Sample config = ConfigManager.load(Sample.class, dir);
    assertTrue(ConfigScreen.hasConfig("screentest"));

    GuiScreen screen = ConfigScreen.create("screentest", "Test mod", "native-parent");
    assertEquals("native-parent", screen.nativeParent());
    Gui.open(screen);

    GuiScrollPanel panel = panel(screen);
    List<GuiButton> toggles = controls(panel, GuiButton.class);
    List<GuiTextField> fields = controls(panel, GuiTextField.class);
    assertEquals(1, toggles.size());
    assertEquals(3, fields.size(), "level, label and tags; the hidden field is not shown");

    toggles.get(0).press();
    fields.get(0).setText("8");
    fields.get(1).setText("changed");
    fields.get(2).setText("x, y, z");

    // Nothing is applied before saving.
    assertFalse(config.enabled);
    assertEquals(3, config.level);

    button(screen, "Save and close").press();

    assertTrue(config.enabled);
    assertEquals(8, config.level);
    assertEquals("changed", config.label);
    assertEquals(List.of("x", "y", "z"), config.tags);
    assertEquals(7, config.secret);
    String file = Files.readString(dir.resolve("screentest.yml"));
    assertTrue(file.contains("level: 8"), file);
    assertTrue(file.contains("enabled: true"), file);
  }

  @Test
  void refusesValueOutsideRange(@TempDir Path dir) throws IOException {
    Sample config = ConfigManager.load(Sample.class, dir);
    GuiScreen screen = ConfigScreen.create("screentest", "Test mod", null);
    Gui.open(screen);
    GuiTextField level = controls(panel(screen), GuiTextField.class).get(0);

    level.setText("99");
    screen.tick();
    assertFalse(button(screen, "Save and close").isActive());
    button(screen, "Save and close").press();
    assertEquals(3, config.level);

    level.setText("5");
    screen.tick();
    assertTrue(button(screen, "Save and close").isActive());
  }

  @Test
  void resetPutsDefaultsInWidgetsOnly(@TempDir Path dir) throws IOException {
    Sample config = ConfigManager.load(Sample.class, dir);
    config.level = 9;
    GuiScreen screen = ConfigScreen.create("screentest", "Test mod", null);
    Gui.open(screen);
    GuiTextField level = controls(panel(screen), GuiTextField.class).get(0);
    assertEquals("9", level.text());

    button(screen, "Reset all").press();

    assertEquals("3", level.text());
    assertEquals(9, config.level);
    assertSame(config, ConfigRegistry.configsOf("screentest").get(0).instance());
  }
}
