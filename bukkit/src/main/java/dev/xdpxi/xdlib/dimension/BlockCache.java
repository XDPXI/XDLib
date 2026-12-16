package dev.xdpxi.xdlib.dimension;

import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.block.data.BlockData;

/** Parses block strings once and shares the result between generation threads. */
final class BlockCache {
  private final ConcurrentHashMap<String, BlockData> cache = new ConcurrentHashMap<>();

  /** Returns the block data. Throws IllegalArgumentException for an unknown block. */
  BlockData get(String block) {
    BlockData d = cache.get(block);
    if (d == null) {
      d = Bukkit.createBlockData(block);
      cache.putIfAbsent(block, d);
    }
    return d;
  }

  /** True when the server knows the block. */
  boolean isValid(String block) {
    try {
      get(block);
      return true;
    } catch (IllegalArgumentException e) {
      return false;
    }
  }
}
