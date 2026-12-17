package dev.xdpxi.xdlib.api.v7.calendar;

import java.time.LocalDate;
import java.time.Month;
import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.function.IntFunction;

/**
 * A recurring event tied to the calendar. An event has one or more <em>anchor</em> dates per year
 * (its main day) and a window of days before and after each anchor in which it counts as active.
 *
 * <pre>{@code
 * SeasonalEvent<String> halloween = SeasonalEvent.builder("halloween")
 *     .fixed(Month.OCTOBER, 31)
 *     .extendedBy(6, 1)
 *     .build();
 * }</pre>
 *
 * @param <K> key type that identifies the event, for example an enum
 */
public final class SeasonalEvent<K> {
  private final K key;
  private final IntFunction<? extends Collection<LocalDate>> anchors;
  private final int extendedBefore;
  private final int extendedAfter;
  private final int fixedBefore;
  private final int fixedAfter;

  private SeasonalEvent(Builder<K> b) {
    this.key = b.key;
    this.anchors = b.anchors;
    this.extendedBefore = b.extendedBefore;
    this.extendedAfter = b.extendedAfter;
    this.fixedBefore = b.fixedBefore;
    this.fixedAfter = b.fixedAfter;
  }

  /** Starts a builder. {@code key} must not be null. */
  public static <K> Builder<K> builder(K key) {
    return new Builder<>(key);
  }

  /** The key that identifies this event. */
  public K key() {
    return key;
  }

  /** Anchor dates (the main day) of this event in {@code year}. Empty when the year is unknown. */
  public Collection<LocalDate> anchors(int year) {
    Collection<LocalDate> result = anchors.apply(year);
    return result == null ? Collections.<LocalDate>emptyList() : result;
  }

  /**
   * Days before and after an anchor in which the event is active.
   *
   * @param extended true for the multi-day window, false for the main day only. A window set with
   *     {@link Builder#spanning} applies in both modes.
   * @return {before, after}
   */
  public int[] span(boolean extended) {
    int before = fixedBefore;
    int after = fixedAfter;
    if (extended) {
      before = Math.max(before, extendedBefore);
      after = Math.max(after, extendedAfter);
    }
    return new int[] {before, after};
  }

  /**
   * The window that contains {@code date}, or null when the event is not active on that date. The
   * windows of the previous and next year are checked too, because a window can cross New Year.
   */
  public DateWindow windowContaining(LocalDate date, boolean extended) {
    int[] span = span(extended);
    for (int y = date.getYear() - 1; y <= date.getYear() + 1; y++) {
      for (LocalDate anchor : anchors(y)) {
        DateWindow window = new DateWindow(anchor.minusDays(span[0]), anchor.plusDays(span[1]));
        if (window.contains(date)) {
          return window;
        }
      }
    }
    return null;
  }

  /** True when the event is active on {@code date}. */
  public boolean isActive(LocalDate date, boolean extended) {
    return windowContaining(date, extended) != null;
  }

  /**
   * First day of the next window that starts after {@code date}, looking this year and the next.
   * Returns null when the event has no known date in that range.
   */
  public LocalDate nextStart(LocalDate date, boolean extended) {
    int[] span = span(extended);
    LocalDate best = null;
    for (int y = date.getYear(); y <= date.getYear() + 1; y++) {
      for (LocalDate anchor : anchors(y)) {
        LocalDate start = anchor.minusDays(span[0]);
        if (start.isAfter(date) && (best == null || start.isBefore(best))) {
          best = start;
        }
      }
    }
    return best;
  }

  /** Builds a {@link SeasonalEvent}. */
  public static final class Builder<K> {
    private final K key;
    private IntFunction<? extends Collection<LocalDate>> anchors;
    private int extendedBefore;
    private int extendedAfter;
    private int fixedBefore;
    private int fixedAfter;

    private Builder(K key) {
      this.key = Objects.requireNonNull(key, "key");
    }

    /** The event falls on the same month and day every year. */
    public Builder<K> fixed(Month month, int day) {
      this.anchors = year -> Collections.singletonList(LocalDate.of(year, month, day));
      return this;
    }

    /** The event date is computed per year, for example with {@link Holidays#easter}. */
    public Builder<K> computed(java.util.function.IntFunction<LocalDate> rule) {
      Objects.requireNonNull(rule, "rule");
      this.anchors = year -> Collections.singletonList(rule.apply(year));
      return this;
    }

    /** The event date comes from a table. Years not in the table have no event. */
    public Builder<K> lookup(Map<Integer, LocalDate> byYear) {
      Objects.requireNonNull(byYear, "byYear");
      this.anchors =
          year -> {
            LocalDate date = byYear.get(year);
            return date == null
                ? Collections.<LocalDate>emptyList()
                : Collections.singletonList(date);
          };
      return this;
    }

    /** Full control: any number of anchor dates per year. */
    public Builder<K> anchors(IntFunction<? extends Collection<LocalDate>> rule) {
      this.anchors = Objects.requireNonNull(rule, "rule");
      return this;
    }

    /**
     * Extra days around the anchor that count only in extended mode. Without extended mode the
     * event lasts one day.
     */
    public Builder<K> extendedBy(int daysBefore, int daysAfter) {
      this.extendedBefore = requireNonNegative(daysBefore);
      this.extendedAfter = requireNonNegative(daysAfter);
      return this;
    }

    /** Days around the anchor that always count, in both modes. */
    public Builder<K> spanning(int daysBefore, int daysAfter) {
      this.fixedBefore = requireNonNegative(daysBefore);
      this.fixedAfter = requireNonNegative(daysAfter);
      return this;
    }

    /**
     * @throws IllegalStateException when no anchor rule was set
     */
    public SeasonalEvent<K> build() {
      if (anchors == null) {
        throw new IllegalStateException("No date rule for event " + key);
      }
      return new SeasonalEvent<>(this);
    }

    private static int requireNonNegative(int days) {
      if (days < 0) {
        throw new IllegalArgumentException("days must not be negative: " + days);
      }
      return days;
    }
  }
}
