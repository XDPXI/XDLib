package dev.xdpxi.xdlib.api.v7.dimension.gen;

/** Read and write access to blocks around a chunk, for feature placement. World coordinates. */
public interface BlockAccess {
  /**
   * Block id (with state when relevant), or null when the position is outside the writable area.
   */
  String get(int x, int y, int z);

  /** Sets a block. Returns false when the position is outside the writable area. */
  boolean set(int x, int y, int z, String block);

  int minY();

  int maxY();
}
