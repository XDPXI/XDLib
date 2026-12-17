package dev.xdpxi.xdlib.api.v7.calendar;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.MonthDay;
import java.util.Objects;

/**
 * Watches a clock for the last seconds before midnight starts a target day, for example a New Year
 * countdown. Call {@link #poll} a few times per second with the current time. It reports each of
 * the last {@code seconds} seconds of the day before the target once, and the moment the target day
 * begins once.
 *
 * <p>An instance keeps state between calls, so use one instance per clock and do not share it
 * between threads.
 */
public final class Countdown {
  /** What a call to {@link #poll} found. */
  public enum Kind {
    /** Nothing new. */
    NONE,
    /** A new second of the countdown. See {@link Tick#secondsLeft()}. */
    COUNT,
    /** Midnight just passed into the target day. */
    ZERO
  }

  /** Result of one {@link #poll}. */
  public static final class Tick {
    private static final Tick NONE = new Tick(Kind.NONE, 0);

    private final Kind kind;
    private final int secondsLeft;

    private Tick(Kind kind, int secondsLeft) {
      this.kind = kind;
      this.secondsLeft = secondsLeft;
    }

    /** What happened. */
    public Kind kind() {
      return kind;
    }

    /** Seconds left, for {@link Kind#COUNT}. 0 for the other kinds. */
    public int secondsLeft() {
      return secondsLeft;
    }
  }

  private final MonthDay target;
  private final int seconds;
  private LocalDate lastDate;
  private int lastCount = -1;

  /**
   * @param target the day the countdown ends on. The countdown runs on the day before it.
   * @param seconds how many seconds to count, 1 to 3600
   * @throws IllegalArgumentException when {@code seconds} is out of range
   */
  public Countdown(MonthDay target, int seconds) {
    this.target = Objects.requireNonNull(target, "target");
    if (seconds < 1 || seconds > 3600) {
      throw new IllegalArgumentException("seconds must be 1 to 3600: " + seconds);
    }
    this.seconds = seconds;
  }

  /** A countdown to midnight at the start of January 1. */
  public static Countdown newYear(int seconds) {
    return new Countdown(MonthDay.of(1, 1), seconds);
  }

  /**
   * Reads the clock. Returns {@link Kind#ZERO} when the date changed to the target day since the
   * last call, so the first call after a restart never reports it.
   */
  public Tick poll(LocalDateTime now) {
    LocalDate date = now.toLocalDate();
    Tick result = Tick.NONE;

    if (lastDate != null && !date.equals(lastDate) && MonthDay.from(date).equals(target)) {
      result = new Tick(Kind.ZERO, 0);
    } else if (MonthDay.from(date.plusDays(1)).equals(target)) {
      int left = 86_400 - now.toLocalTime().toSecondOfDay();
      if (left >= 1 && left <= seconds && left != lastCount) {
        lastCount = left;
        result = new Tick(Kind.COUNT, left);
      }
    } else {
      lastCount = -1;
    }
    lastDate = date;
    return result;
  }
}
