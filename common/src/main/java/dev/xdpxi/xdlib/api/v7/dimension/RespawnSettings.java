package dev.xdpxi.xdlib.api.v7.dimension;

/** Where players respawn and what happens when they use a bed here. */
public class RespawnSettings {
  /** Dimension id where players without a bed or anchor respawn. Null uses the game default. */
  public String respawnDimension;

  /** Native backends: a bed in a dimension where beds do not work explodes, as in the Nether. */
  public boolean bedExplodes = true;

  public RespawnSettings respawnDimension(String v) {
    respawnDimension = v;
    return this;
  }

  public RespawnSettings bedExplodes(boolean v) {
    bedExplodes = v;
    return this;
  }
}
