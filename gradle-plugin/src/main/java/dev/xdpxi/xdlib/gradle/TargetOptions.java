package dev.xdpxi.xdlib.gradle;

import java.util.ArrayList;
import java.util.List;

/** Settings of one configured target. */
public class TargetOptions {
  private final Target target;
  private final List<String> sharedLayers = new ArrayList<>();
  private boolean mojangMappings;

  TargetOptions(Target target) {
    this.target = target;
  }

  public Target getTarget() {
    return target;
  }

  /**
   * Adds extra source folders {@code src/<name>} to this target. Use it to share code between some
   * targets, for example {@code layers("legacy")} on the Java 8 Forge targets.
   */
  public void layers(String... names) {
    for (String name : names) {
      if (!name.matches("[A-Za-z0-9._-]+") || name.startsWith(".")) {
        throw new IllegalArgumentException("Invalid source layer name: " + name);
      }
      sharedLayers.add(name);
    }
  }

  /** Fabric up to 1.21.11 only: compile with Mojang names in place of Yarn names. */
  public void mojangMappings() {
    if (target.toolchain() != Toolchain.LOOM_REMAP) {
      throw new IllegalArgumentException(
          "mojangMappings() applies only to Fabric 1.21.11 and older, not to " + target.id() + ".");
    }
    mojangMappings = true;
  }

  List<String> sharedLayers() {
    return sharedLayers;
  }

  boolean usesMojangMappings() {
    return mojangMappings;
  }
}
