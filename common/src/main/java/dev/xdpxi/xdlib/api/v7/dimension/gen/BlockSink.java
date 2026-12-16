package dev.xdpxi.xdlib.api.v7.dimension.gen;

/** Receives generated blocks. Coordinates are chunk local x and z (0 to 15) and world y. */
public interface BlockSink {
  void set(int x, int y, int z, String block);
}
