package dev.xdpxi.xdlib.gradle;

import java.io.Serializable;
import java.util.List;

/**
 * One row of the catalog: a loader and Minecraft version that XDLib supports.
 *
 * @param minecraft the Minecraft version of the XDLib module
 * @param gameVersions the Minecraft versions that the JAR accepts
 * @param java the Java version of the compiled classes
 * @param platformVersion Forge or NeoForge version, Fabric loader version, or platform API version
 * @param mappings Yarn build for {@link Toolchain#LOOM_REMAP}, empty otherwise
 * @param fabricApi Fabric API version, empty for other loaders
 */
public record Target(
    Loader loader,
    String minecraft,
    List<String> gameVersions,
    Toolchain toolchain,
    int java,
    String platformVersion,
    String mappings,
    String fabricApi)
    implements Serializable {

  /** Identifier such as {@code forge-1.7.10} or {@code bukkit}. */
  public String id() {
    return loader.isPlugin() ? loader.id() : loader.id() + "-" + minecraft;
  }

  public String buildTaskName() {
    return "buildMod" + suffix();
  }

  public String generateTaskName() {
    return "generateMod" + suffix();
  }

  private String suffix() {
    return loader.taskName() + (loader.isPlugin() ? "" : minecraft.replace(".", ""));
  }

  /** XDLib artifact for this target, without group and version. */
  public String xdlibArtifact() {
    return "xdlib-" + id();
  }

  /** Gradle version that the tooling of this target needs. */
  public String gradleVersion() {
    return toolchain == Toolchain.FORGE_GRADLE5 ? "7.6.4" : "9.9.4";
  }

  /**
   * Java version that runs the Gradle build of this target. The Gradle 9 builds use Java 25, as
   * XDLib does: RetroFuturaGradle does not load on an older Java.
   */
  public int gradleJava() {
    return toolchain == Toolchain.FORGE_GRADLE5 ? 17 : 25;
  }
}
