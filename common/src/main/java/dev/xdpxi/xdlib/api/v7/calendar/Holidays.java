package dev.xdpxi.xdlib.api.v7.calendar;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.Month;
import java.time.temporal.TemporalAdjusters;

/** Date rules for holidays that do not fall on a fixed day of the month. */
public final class Holidays {
  private Holidays() {}

  /**
   * Date of Western (Gregorian) Easter Sunday, from the anonymous Gregorian algorithm (Meeus, Jones
   * and Butcher). Valid for every year of the Gregorian calendar.
   */
  public static LocalDate easter(int year) {
    int a = year % 19;
    int b = year / 100;
    int c = year % 100;
    int d = b / 4;
    int e = b % 4;
    int f = (b + 8) / 25;
    int g = (b - f + 1) / 3;
    int h = (19 * a + b - d - g + 15) % 30;
    int i = c / 4;
    int k = c % 4;
    int l = (32 + 2 * e + 2 * i - h - k) % 7;
    int m = (a + 11 * h + 22 * l) / 451;
    int month = (h + l - 7 * m + 114) / 31;
    int day = ((h + l - 7 * m + 114) % 31) + 1;
    return LocalDate.of(year, month, day);
  }

  /**
   * The {@code n}th given weekday of a month, for example the 4th Thursday of November.
   *
   * @param n 1 to 5. Use -1 for the last such weekday of the month.
   * @throws IllegalArgumentException when {@code n} is 0 or out of range
   */
  public static LocalDate nthWeekday(int year, Month month, DayOfWeek day, int n) {
    if (n < -1 || n == 0 || n > 5) {
      throw new IllegalArgumentException("n must be 1 to 5, or -1 for the last: " + n);
    }
    LocalDate first = LocalDate.of(year, month, 1);
    if (n == -1) {
      return first.with(TemporalAdjusters.lastInMonth(day));
    }
    LocalDate date = first.with(TemporalAdjusters.dayOfWeekInMonth(n, day));
    if (date.getMonth() != month) {
      throw new IllegalArgumentException(
          "No weekday " + n + " " + day + " in " + month + " " + year);
    }
    return date;
  }

  /** Date of US Thanksgiving, the 4th Thursday of November. */
  public static LocalDate thanksgiving(int year) {
    return nthWeekday(year, Month.NOVEMBER, DayOfWeek.THURSDAY, 4);
  }
}
