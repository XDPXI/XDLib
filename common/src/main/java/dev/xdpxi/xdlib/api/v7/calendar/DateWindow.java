package dev.xdpxi.xdlib.api.v7.calendar;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

/** An inclusive range of dates. */
public final class DateWindow {
  private final LocalDate start;
  private final LocalDate end;

  /**
   * @throws IllegalArgumentException when {@code end} is before {@code start}
   */
  public DateWindow(LocalDate start, LocalDate end) {
    this.start = Objects.requireNonNull(start, "start");
    this.end = Objects.requireNonNull(end, "end");
    if (end.isBefore(start)) {
      throw new IllegalArgumentException("end " + end + " is before start " + start);
    }
  }

  /** First day of the window. */
  public LocalDate start() {
    return start;
  }

  /** Last day of the window (inclusive). */
  public LocalDate end() {
    return end;
  }

  /** True when {@code date} is the start, the end, or between them. */
  public boolean contains(LocalDate date) {
    return !date.isBefore(start) && !date.isAfter(end);
  }

  /**
   * Whole days left in the window, counting {@code date} itself. 1 means {@code date} is the last
   * day. Returns 0 when {@code date} is outside the window.
   */
  public long daysLeft(LocalDate date) {
    return contains(date) ? ChronoUnit.DAYS.between(date, end) + 1 : 0;
  }

  @Override
  public boolean equals(Object o) {
    if (!(o instanceof DateWindow)) {
      return false;
    }
    DateWindow other = (DateWindow) o;
    return start.equals(other.start) && end.equals(other.end);
  }

  @Override
  public int hashCode() {
    return Objects.hash(start, end);
  }

  @Override
  public String toString() {
    return start + ".." + end;
  }
}
