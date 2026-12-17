package dev.xdpxi.xdlib.api.v7.util;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * Keeps the result of a supplier for a short time. Use it for a value that is read very often but
 * only needs to be right to within a second or so, for example a lookup that runs per block in a
 * render loop. Safe to call from many threads. Two threads may compute at the same time, and the
 * supplier then runs twice. The supplier must be cheap to repeat.
 *
 * @param <T> type of the cached value
 */
public final class TimedCache<T> {
  private static final class Entry<T> {
    private final T value;
    private final long at;

    private Entry(T value, long at) {
      this.value = value;
      this.at = at;
    }
  }

  private final Supplier<? extends T> source;
  private final long ttlMillis;
  private volatile Entry<T> entry;

  /**
   * @param source computes a fresh value
   * @param ttlMillis how long a value stays valid, in milliseconds. 0 or less disables caching.
   */
  public TimedCache(Supplier<? extends T> source, long ttlMillis) {
    this.source = Objects.requireNonNull(source, "source");
    this.ttlMillis = ttlMillis;
  }

  /** The cached value, or a fresh one when the cached value is older than the time to live. */
  public T get() {
    long now = System.currentTimeMillis();
    Entry<T> current = entry;
    if (current != null && now - current.at <= ttlMillis) {
      return current.value;
    }
    T value = source.get();
    entry = new Entry<T>(value, now);
    return value;
  }

  /** Drops the cached value, so the next {@link #get} computes a new one. */
  public void invalidate() {
    entry = null;
  }
}
