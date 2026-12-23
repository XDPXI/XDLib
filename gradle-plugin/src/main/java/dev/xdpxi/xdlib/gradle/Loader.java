package dev.xdpxi.xdlib.gradle;

/** A platform that XDLib supports. */
public enum Loader {
  FABRIC("fabric", "Fabric"),
  FORGE("forge", "Forge"),
  NEOFORGE("neoforge", "NeoForge"),
  BUKKIT("bukkit", "Bukkit"),
  BUNGEECORD("bungeecord", "BungeeCord"),
  VELOCITY("velocity", "Velocity");

  private final String id;
  private final String taskName;

  Loader(String id, String taskName) {
    this.id = id;
    this.taskName = taskName;
  }

  public String id() {
    return id;
  }

  public String taskName() {
    return taskName;
  }

  /** True for server and proxy platforms. One plugin JAR covers many Minecraft versions. */
  public boolean isPlugin() {
    return this == BUKKIT || this == BUNGEECORD || this == VELOCITY;
  }
}
