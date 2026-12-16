package dev.xdpxi.xdlib.api.v7.dimension.platform;

import dev.xdpxi.xdlib.api.v7.dimension.Dimension;
import dev.xdpxi.xdlib.api.v7.dimension.DimensionId;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collection;

/**
 * Used on platforms that cannot create dimensions, such as Minecraft before 1.19 (no data driven
 * dimensions) or proxies. Registration still works, so code that registers dimensions loads without
 * errors. {@link #apply} reports why nothing was created.
 */
public final class UnsupportedBackend implements DimensionBackend {
  private final String platform;
  private final String reason;
  private final Path configDir;

  public UnsupportedBackend(String platform, String reason, Path configDir) {
    this.platform = platform;
    this.reason = reason;
    this.configDir = configDir == null ? Paths.get("config", "xdlib", "dimensions") : configDir;
  }

  public String reason() {
    return reason;
  }

  @Override
  public String name() {
    return platform;
  }

  @Override
  public Capabilities capabilities() {
    return Capabilities.none(reason);
  }

  @Override
  public Path dimensionConfigDir() {
    return configDir;
  }

  @Override
  public ApplyReport apply(Collection<Dimension> all) {
    ApplyReport r = new ApplyReport();
    if (!all.isEmpty()) r.warnings.add("Dimensions API is not available here: " + reason);
    return r;
  }

  @Override
  public boolean unload(DimensionId id) {
    return false;
  }
}
