package dev.xdpxi.xdlib.api.v7.calendar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.Month;
import java.util.Arrays;
import java.util.Collections;
import org.junit.jupiter.api.Test;

class EventCalendarTest {
  private static final SeasonalEvent<String> NEW_YEAR =
      SeasonalEvent.builder("new_year").fixed(Month.JANUARY, 1).extendedBy(1, 1).build();
  private static final SeasonalEvent<String> EASTER =
      SeasonalEvent.builder("easter").computed(Holidays::easter).extendedBy(2, 1).build();
  private static final SeasonalEvent<String> HALLOWEEN =
      SeasonalEvent.builder("halloween").fixed(Month.OCTOBER, 31).extendedBy(6, 1).build();
  private static final SeasonalEvent<String> CHRISTMAS =
      SeasonalEvent.builder("christmas").fixed(Month.DECEMBER, 25).spanning(24, 6).build();
  private static final SeasonalEvent<String> LUNAR =
      SeasonalEvent.builder("lunar")
          .lookup(Collections.singletonMap(2026, LocalDate.of(2026, 2, 17)))
          .extendedBy(0, 14)
          .build();
  private static final EventCalendar<String> CAL =
      EventCalendar.of(NEW_YEAR, EASTER, HALLOWEEN, CHRISTMAS, LUNAR);

  @Test
  void easterMatchesKnownDates() {
    assertEquals(LocalDate.of(2024, 3, 31), Holidays.easter(2024));
    assertEquals(LocalDate.of(2025, 4, 20), Holidays.easter(2025));
    assertEquals(LocalDate.of(2026, 4, 5), Holidays.easter(2026));
    assertEquals(LocalDate.of(2038, 4, 25), Holidays.easter(2038));
  }

  @Test
  void nthWeekday() {
    assertEquals(LocalDate.of(2026, 11, 26), Holidays.thanksgiving(2026));
    assertEquals(
        LocalDate.of(2026, 11, 26),
        Holidays.nthWeekday(2026, Month.NOVEMBER, DayOfWeek.THURSDAY, -1));
    assertThrows(
        IllegalArgumentException.class,
        () -> Holidays.nthWeekday(2026, Month.FEBRUARY, DayOfWeek.MONDAY, 5));
    assertThrows(
        IllegalArgumentException.class,
        () -> Holidays.nthWeekday(2026, Month.FEBRUARY, DayOfWeek.MONDAY, 0));
  }

  @Test
  void extendedWindowCrossesNewYear() {
    assertTrue(NEW_YEAR.isActive(LocalDate.of(2026, 12, 31), true));
    assertTrue(NEW_YEAR.isActive(LocalDate.of(2027, 1, 2), true));
    assertFalse(NEW_YEAR.isActive(LocalDate.of(2027, 1, 3), true));
    assertFalse(NEW_YEAR.isActive(LocalDate.of(2026, 12, 31), false));
    assertTrue(NEW_YEAR.isActive(LocalDate.of(2027, 1, 1), false));
  }

  @Test
  void spanningWindowAppliesWithoutExtendedMode() {
    assertTrue(CHRISTMAS.isActive(LocalDate.of(2026, 12, 1), false));
    assertTrue(CHRISTMAS.isActive(LocalDate.of(2026, 12, 31), false));
    assertFalse(CHRISTMAS.isActive(LocalDate.of(2026, 11, 30), true));
  }

  @Test
  void activeKeepsCalendarOrder() {
    assertEquals(
        Arrays.asList("new_year", "christmas"), CAL.active(LocalDate.of(2026, 12, 31), true));
    assertEquals(
        Collections.singletonList("christmas"), CAL.active(LocalDate.of(2026, 12, 31), false));
  }

  @Test
  void lookupHasNoEventInUnknownYear() {
    assertTrue(LUNAR.isActive(LocalDate.of(2026, 3, 3), true));
    assertFalse(LUNAR.isActive(LocalDate.of(2027, 2, 17), true));
    assertTrue(LUNAR.anchors(2027).isEmpty());
  }

  @Test
  void daysRemainingCountsToday() {
    assertEquals(14, CAL.daysRemaining("christmas", LocalDate.of(2026, 12, 18), true));
    assertEquals(1, CAL.daysRemaining("christmas", LocalDate.of(2026, 12, 31), true));
    assertEquals(0, CAL.daysRemaining("christmas", LocalDate.of(2026, 6, 1), true));
    assertEquals(0, CAL.daysRemaining("missing", LocalDate.of(2026, 12, 18), true));
  }

  @Test
  void nextLooksAcrossYearBoundary() {
    // New Year 2027 already started on Dec 31, so the next start is Easter 2027 (Mar 28) minus 2
    // days.
    EventCalendar.Upcoming<String> next = CAL.next(LocalDate.of(2026, 12, 31), true);
    assertNotNull(next);
    assertEquals("easter", next.key());
    assertEquals(
        java.time.temporal.ChronoUnit.DAYS.between(
            LocalDate.of(2026, 12, 31), LocalDate.of(2027, 3, 26)),
        next.days());
  }

  @Test
  void nextPicksEarliestStart() {
    EventCalendar.Upcoming<String> next = CAL.next(LocalDate.of(2026, 10, 1), true);
    assertEquals("halloween", next.key());
    assertEquals(24, next.days()); // Oct 25 is the start of the window
  }

  @Test
  void nextIsNullWithoutDates() {
    EventCalendar<String> empty =
        EventCalendar.of(
            SeasonalEvent.builder("x").anchors(y -> Collections.<LocalDate>emptyList()).build());
    assertNull(empty.next(LocalDate.of(2026, 1, 1), true));
  }

  @Test
  void duplicateKeysAreRejected() {
    assertThrows(IllegalArgumentException.class, () -> EventCalendar.of(NEW_YEAR, NEW_YEAR));
  }

  @Test
  void builderNeedsDateRule() {
    assertThrows(IllegalStateException.class, () -> SeasonalEvent.builder("x").build());
  }
}
