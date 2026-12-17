package dev.xdpxi.xdlib.api.v7.calendar;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * A set of {@link SeasonalEvent}s that answers "what is active today" and "what comes next".
 * Instances are immutable and safe to share between threads. Pass the date in on every call, so a
 * long running server follows the calendar past midnight.
 *
 * @param <K> key type of the events
 */
public final class EventCalendar<K> {
  /** The next event to start and the number of days until it does. */
  public static final class Upcoming<K> {
    private final K key;
    private final long days;

    private Upcoming(K key, long days) {
      this.key = key;
      this.days = days;
    }

    /** Key of the event. */
    public K key() {
      return key;
    }

    /** Days from the query date to the first day of the event. Always at least 1. */
    public long days() {
      return days;
    }
  }

  private final Map<K, SeasonalEvent<K>> events;

  private EventCalendar(Map<K, SeasonalEvent<K>> events) {
    this.events = events;
  }

  /**
   * Creates a calendar. Event order is kept: it decides the order of {@link #active} and which
   * event wins a tie in {@link #next}.
   *
   * @throws IllegalArgumentException when two events share a key
   */
  @SafeVarargs
  public static <K> EventCalendar<K> of(SeasonalEvent<K>... events) {
    Map<K, SeasonalEvent<K>> map = new LinkedHashMap<>();
    for (SeasonalEvent<K> event : events) {
      if (map.put(event.key(), event) != null) {
        throw new IllegalArgumentException("Duplicate event key: " + event.key());
      }
    }
    return new EventCalendar<>(Collections.unmodifiableMap(map));
  }

  /** All events, in the order they were given. */
  public List<SeasonalEvent<K>> events() {
    return Collections.unmodifiableList(new ArrayList<>(events.values()));
  }

  /** Keys of the events active on {@code date}, in calendar order. */
  public List<K> active(LocalDate date, boolean extended) {
    List<K> result = new ArrayList<>();
    for (SeasonalEvent<K> event : events.values()) {
      if (event.isActive(date, extended)) {
        result.add(event.key());
      }
    }
    return result;
  }

  /** True when the event with this key is active on {@code date}. Unknown keys are never active. */
  public boolean isActive(K key, LocalDate date, boolean extended) {
    SeasonalEvent<K> event = events.get(key);
    return event != null && event.isActive(date, extended);
  }

  /**
   * Whole days left in the event window that contains {@code date}, counting today. Returns 0 when
   * the event is not active by date or the key is unknown.
   */
  public long daysRemaining(K key, LocalDate date, boolean extended) {
    SeasonalEvent<K> event = events.get(key);
    DateWindow window = event == null ? null : event.windowContaining(date, extended);
    return window == null ? 0 : window.daysLeft(date);
  }

  /**
   * The event that starts soonest after {@code date}. Looks across the year boundary.
   *
   * @return the event, or null when no event has a date in range
   */
  public Upcoming<K> next(LocalDate date, boolean extended) {
    K bestKey = null;
    long bestDays = Long.MAX_VALUE;
    for (SeasonalEvent<K> event : events.values()) {
      LocalDate start = event.nextStart(date, extended);
      if (start == null) {
        continue;
      }
      long days = java.time.temporal.ChronoUnit.DAYS.between(date, start);
      if (days < bestDays) {
        bestDays = days;
        bestKey = event.key();
      }
    }
    return bestKey == null ? null : new Upcoming<>(bestKey, bestDays);
  }

  /** Looks up an event by key, or null. */
  public SeasonalEvent<K> get(K key) {
    return events.get(Objects.requireNonNull(key, "key"));
  }
}
