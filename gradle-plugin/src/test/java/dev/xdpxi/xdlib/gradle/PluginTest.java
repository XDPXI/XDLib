package dev.xdpxi.xdlib.gradle;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.gradle.testkit.runner.GradleRunner;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PluginTest {
  @TempDir Path project;

  private GradleRunner runner(String targets, String... arguments) throws IOException {
    Files.writeString(project.resolve("settings.gradle.kts"), "rootProject.name = \"MyMod\"\n");
    Files.writeString(
        project.resolve("build.gradle.kts"),
        """
        plugins { id("dev.xdpxi.xdlib-mod") }
        xdlibMod {
            modId = "mymod"
            modName = "My \\"Mod\\""
            entrypoint = "com.example.MyMod"
            clientEntrypoint = "com.example.MyClient"
            targets { %s }
        }
        """
            .formatted(targets));
    return GradleRunner.create()
        .withProjectDir(project.toFile())
        .withPluginClasspath()
        .withArguments(arguments);
  }

  @Test
  void generatesEveryTarget() throws IOException {
    var tasks = new java.util.ArrayList<String>();
    Catalog.all().forEach(t -> tasks.add(t.generateTaskName()));
    tasks.add("--configuration-cache");
    runner("all()", tasks.toArray(String[]::new)).build();

    for (Target target : Catalog.all()) {
      Path folder = project.resolve("build/xdlib/" + target.id());
      String script = Files.readString(folder.resolve("build.gradle"));
      assertTrue(!script.matches("(?s).*@[a-zA-Z]+@.*"), target.id() + " has an open token");
      try (var files = Files.walk(folder.resolve("generated"))) {
        for (Path file : files.filter(Files::isRegularFile).toList()) {
          String text = Files.readString(file);
          if (file.toString().endsWith("mods.toml")) {
            assertTrue(
                count(text, "modId = ") - 1 == count(text, "versionRange = "),
                target.id() + " has a dependency without versionRange");
          }
          assertTrue(
              !text.matches("(?s).*@(package|entrypoint|clientEntrypoint|modId|setupEvent)@.*"),
              file.toString());
        }
      }
    }
  }

  @Test
  void groovyTargetBlockConfiguresTheTarget() throws IOException {
    Files.writeString(project.resolve("settings.gradle"), "rootProject.name = 'MyMod'\n");
    Files.writeString(
        project.resolve("build.gradle"),
        """
        plugins { id 'dev.xdpxi.xdlib-mod' }
        xdlibMod {
            targets {
                fabric('1.21.1') {
                    layers('legacy')
                    mojangMappings()
                }
                bukkit { layers('server') }
            }
        }
        """);
    GradleRunner.create()
        .withProjectDir(project.toFile())
        .withPluginClasspath()
        .withArguments("tasks")
        .build();
  }

  private static int count(String text, String part) {
    return text.split(java.util.regex.Pattern.quote(part), -1).length - 1;
  }

  @Test
  void rejectsUnsupportedTarget() throws IOException {
    String output = runner("forge(\"1.8.9\")", "tasks").buildAndFail().getOutput();
    assertTrue(output.contains("XDLib does not support forge 1.8.9"), output);
  }

  @Test
  void makesOneTaskPerTarget() throws IOException {
    String output =
        runner("forge(\"1.7.10\"); neoforge(\"1.21.1\")", "tasks", "--group", "xdlib")
            .build()
            .getOutput();
    assertTrue(output.contains("buildMod -"), output);
    assertTrue(output.contains("buildModForge1710"), output);
    assertTrue(output.contains("buildModNeoForge1211"), output);
  }
}
