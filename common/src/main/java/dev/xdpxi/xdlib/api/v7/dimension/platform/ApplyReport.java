package dev.xdpxi.xdlib.api.v7.dimension.platform;

import java.util.ArrayList;
import java.util.List;

/** Outcome of {@link DimensionBackend#apply}. */
public final class ApplyReport {
  public final List<String> messages = new ArrayList<>();
  public final List<String> warnings = new ArrayList<>();
  public final List<String> errors = new ArrayList<>();

  /** True when a game or world restart is needed before the change is visible. */
  public boolean restartRequired;

  public boolean ok() {
    return errors.isEmpty();
  }
}
