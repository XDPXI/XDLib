package dev.xdpxi.xdlib.gradle;

import static dev.xdpxi.xdlib.gradle.TargetGenerator.javaString;
import static dev.xdpxi.xdlib.gradle.TargetGenerator.writeFile;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;

/** Writes the mod descriptor that each loader reads. JSON and TOML use the same escapes. */
final class Descriptors {
  private final TargetPlan plan;
  private final Target target;

  Descriptors(TargetPlan plan) {
    this.plan = plan;
    this.target = plan.target();
  }

  void write(Path resources) throws IOException {
    switch (target.loader()) {
      case FABRIC -> writeFile(resources.resolve("fabric.mod.json"), List.of(fabric()));
      case NEOFORGE -> {
        String name = target.minecraft().equals("1.20.4") ? "mods.toml" : "neoforge.mods.toml";
        writeFile(resources.resolve("META-INF/" + name), List.of(toml()));
        packMeta(resources);
      }
      case FORGE -> {
        if (target.toolchain() == Toolchain.RETROFUTURA) {
          writeFile(resources.resolve("mcmod.info"), List.of(mcmod()));
        } else {
          writeFile(resources.resolve("META-INF/mods.toml"), List.of(toml()));
        }
        packMeta(resources);
      }
      case BUKKIT -> writeFile(resources.resolve("plugin.yml"), List.of(bukkit()));
      case BUNGEECORD -> writeFile(resources.resolve("bungee.yml"), List.of(bungee()));
      case VELOCITY -> {
        // The Velocity annotation processor writes velocity-plugin.json.
      }
    }
  }

  private String fabric() {
    String pkg = TargetGenerator.bootstrapPackage(plan);
    String client =
        plan.clientEntrypoint().isEmpty()
            ? ""
            : ",\n    \"client\": [\"" + pkg + ".XdlibClientBootstrap\"]";
    String versions =
        target.gameVersions().stream()
            .map(v -> "\"" + v + "\"")
            .collect(Collectors.joining(", "));
    return """
        {
          "schemaVersion": 1,
          "id": "%s",
          "version": "%s",
          "name": "%s",
          "description": "%s",
          "authors": [%s],
          "license": "%s",
          "environment": "*",
          "entrypoints": {
            "main": ["%s.XdlibBootstrap"]%s
          },
          "depends": {
            "fabricloader": ">=%s",
            "minecraft": [%s],
            "java": ">=%d",
            "fabric-api": "*",
            "xdlib": "*"
          }
        }
        """
        .formatted(
            plan.modId(),
            javaString(plan.modVersion() + "+" + target.id()),
            javaString(plan.modName()),
            javaString(plan.description()),
            strings(plan.authors()),
            javaString(plan.license()),
            pkg,
            client,
            target.platformVersion(),
            versions,
            target.java());
  }

  private String toml() {
    boolean neo = target.loader() == Loader.NEOFORGE;
    String loader = neo ? "neoforge" : "forge";
    String required = neo ? "type = \"required\"" : "mandatory = true";
    String major = target.platformVersion().split("\\.")[0];
    String loaderRange = neo ? "[1,)" : "[" + major + ",)";
    String platformRange = "[" + major + ",)";
    List<String> games = target.gameVersions();
    String minecraftRange =
        games.size() == 1
            ? "[" + games.get(0) + "]"
            : "[" + games.get(0) + "," + games.get(games.size() - 1) + "]";

    StringBuilder out = new StringBuilder();
    out.append("modLoader = \"javafml\"\n")
        .append("loaderVersion = \"").append(loaderRange).append("\"\n")
        .append("license = \"").append(javaString(plan.license())).append("\"\n\n")
        .append("[[mods]]\n")
        .append("modId = \"").append(plan.modId()).append("\"\n")
        .append("version = \"").append(javaString(plan.modVersion())).append("\"\n")
        .append("displayName = \"").append(javaString(plan.modName())).append("\"\n")
        .append("description = \"").append(javaString(plan.description())).append("\"\n")
        .append("authors = \"")
        .append(javaString(String.join(", ", plan.authors())))
        .append("\"\n");
    dependency(out, "minecraft", required, minecraftRange, "NONE");
    dependency(out, loader, required, platformRange, "NONE");
    // Forge reads a missing range as an empty range, which no version satisfies.
    dependency(out, "xdlib", required, "[0,)", "AFTER");
    return out.toString();
  }

  private void dependency(
      StringBuilder out, String modId, String required, String range, String ordering) {
    out.append("\n[[dependencies.").append(plan.modId()).append("]]\n")
        .append("modId = \"").append(modId).append("\"\n")
        .append(required).append('\n');
    out.append("versionRange = \"").append(range).append("\"\n");
    out.append("ordering = \"").append(ordering).append("\"\n").append("side = \"BOTH\"\n");
  }

  private void packMeta(Path resources) throws IOException {
    int format =
        switch (target.minecraft()) {
          case "1.7.10" -> 1;
          case "1.12.2" -> 3;
          case "1.16.5" -> 6;
          case "1.19.2" -> 9;
          case "1.19.4" -> 13;
          case "1.20.1" -> 15;
          default -> 0;
        };
    if (format == 0) {
      return; // NeoForge does not need pack.mcmeta.
    }
    writeFile(
        resources.resolve("pack.mcmeta"),
        List.of(
            "{\"pack\": {\"description\": \"%s\", \"pack_format\": %d}}\n"
                .formatted(javaString(plan.modName()), format)));
  }

  private String mcmod() {
    return """
        [
          {
            "modid": "%s",
            "name": "%s",
            "description": "%s",
            "version": "%s",
            "mcversion": "%s",
            "authorList": [%s],
            "requiredMods": ["xdlib"],
            "dependencies": ["xdlib"]
          }
        ]
        """
        .formatted(
            plan.modId(),
            javaString(plan.modName()),
            javaString(plan.description()),
            javaString(plan.modVersion()),
            target.minecraft(),
            strings(plan.authors()));
  }

  private String bukkit() {
    return """
        name: "%s"
        version: "%s"
        description: "%s"
        authors: [%s]
        main: %s.XdlibBootstrap
        api-version: "1.13"
        depend: [xdlib]
        """
        .formatted(
            plan.modId(),
            javaString(plan.modVersion()),
            javaString(plan.description()),
            strings(plan.authors()),
            TargetGenerator.bootstrapPackage(plan));
  }

  private String bungee() {
    return """
        name: "%s"
        version: "%s"
        description: "%s"
        author: "%s"
        main: %s.XdlibBootstrap
        depends: [xdlib]
        """
        .formatted(
            plan.modId(),
            javaString(plan.modVersion()),
            javaString(plan.description()),
            javaString(String.join(", ", plan.authors())),
            TargetGenerator.bootstrapPackage(plan));
  }

  private static String strings(List<String> values) {
    return values.stream()
        .map(v -> "\"" + javaString(v) + "\"")
        .collect(Collectors.joining(", "));
  }
}
