package dev.xdpxi.xdlib.api.v7.dimension.platform;

import static dev.xdpxi.xdlib.Common.log;

import dev.xdpxi.xdlib.api.v7.dimension.DimensionId;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Remembers the {@link DimensionState} of every dimension of a backend and logs each change with a
 * fixed wording, so a log tells "definition registered" from "dimension loaded by the server".
 */
public final class DimensionTracker {
  private final Map<DimensionId, DimensionState> states = new LinkedHashMap<>();
  private final Map<DimensionId, String> notes = new LinkedHashMap<>();

  public synchronized DimensionState state(DimensionId id) {
    DimensionState s = states.get(id);
    return s == null ? DimensionState.UNAVAILABLE : s;
  }

  public synchronized String note(DimensionId id) {
    return notes.get(id);
  }

  public synchronized Map<DimensionId, DimensionState> snapshot() {
    return Collections.unmodifiableMap(new LinkedHashMap<>(states));
  }

  public synchronized void defined(DimensionId id) {
    if (states.containsKey(id)) return;
    states.put(id, DimensionState.DEFINED);
    log.info("[Dimensions] DEFINED {}: definition registered. No world exists yet.", id);
  }

  public synchronized void created(DimensionId id, String detail) {
    states.put(id, DimensionState.CREATED);
    log.info("[Dimensions] CREATED {}: {}", id, detail);
  }

  public synchronized void loaded(DimensionId id, String detail) {
    states.put(id, DimensionState.LOADED);
    notes.remove(id);
    log.info("[Dimensions] LOADED {}: the server holds this dimension. {}", id, detail);
  }

  public synchronized void unavailable(DimensionId id, String reason) {
    states.put(id, DimensionState.UNAVAILABLE);
    notes.put(id, reason);
    log.warn("[Dimensions] UNAVAILABLE {}: {}", id, reason);
  }

  public synchronized void failed(DimensionId id, String reason, Throwable t) {
    states.put(id, DimensionState.FAILED);
    notes.put(id, reason);
    if (t == null) log.error("[Dimensions] FAILED {}: initialization failed. {}", id, reason);
    else log.error("[Dimensions] FAILED " + id + ": initialization failed. " + reason, t);
  }

  public synchronized void remove(DimensionId id) {
    states.remove(id);
    notes.remove(id);
  }
}
