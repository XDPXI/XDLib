package dev.xdpxi.xdlib.gradle;

/** The build tooling that a target uses. Each value has a build script template. */
public enum Toolchain {
  /** Fabric Loom with remapping (obfuscated Minecraft, up to 1.21.11). */
  LOOM_REMAP("loom-remap", "remapJar"),
  /** Fabric Loom for Minecraft 26.x, which is not obfuscated. */
  LOOM("loom", "jar"),
  NEOFORGE("neoforge", "jar"),
  /** ModDevGradle legacy mode for Forge 1.19.2 to 1.20.1. */
  LEGACY_FORGE("legacyforge", "reobfJar"),
  /** ForgeGradle 5 on Gradle 7, for Forge 1.16.5. */
  FORGE_GRADLE5("forgegradle5", "jar"),
  /** RetroFuturaGradle for Forge 1.7.10 and 1.12.2. */
  RETROFUTURA("retrofutura", "reobfJar"),
  BUKKIT("bukkit", "jar"),
  BUNGEECORD("bungeecord", "jar"),
  VELOCITY("velocity", "jar");

  private final String template;
  private final String jarTask;

  Toolchain(String template, String jarTask) {
    this.template = template;
    this.jarTask = jarTask;
  }

  public String template() {
    return template;
  }

  /** The task that makes the distributable JAR. */
  public String jarTask() {
    return jarTask;
  }
}
