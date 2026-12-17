package dev.xdpxi.xdlib.api.v7.calendar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDateTime;
import java.time.MonthDay;
import org.junit.jupiter.api.Test;

class CountdownTest {
  @Test
  void countsEachSecondOnce() {
    Countdown clock = Countdown.newYear(10);
    assertEquals(
        Countdown.Kind.NONE, clock.poll(LocalDateTime.of(2026, 12, 31, 23, 59, 49)).kind());
    Countdown.Tick tick = clock.poll(LocalDateTime.of(2026, 12, 31, 23, 59, 50));
    assertEquals(Countdown.Kind.COUNT, tick.kind());
    assertEquals(10, tick.secondsLeft());
    assertEquals(
        Countdown.Kind.NONE, clock.poll(LocalDateTime.of(2026, 12, 31, 23, 59, 50)).kind());
    assertEquals(1, clock.poll(LocalDateTime.of(2026, 12, 31, 23, 59, 59)).secondsLeft());
  }

  @Test
  void reportsZeroWhenTargetDayStarts() {
    Countdown clock = Countdown.newYear(10);
    clock.poll(LocalDateTime.of(2026, 12, 31, 23, 59, 59));
    assertEquals(Countdown.Kind.ZERO, clock.poll(LocalDateTime.of(2027, 1, 1, 0, 0, 0)).kind());
    assertEquals(Countdown.Kind.NONE, clock.poll(LocalDateTime.of(2027, 1, 1, 0, 0, 1)).kind());
  }

  @Test
  void firstPollOnTargetDayIsNotZero() {
    Countdown clock = Countdown.newYear(10);
    assertEquals(Countdown.Kind.NONE, clock.poll(LocalDateTime.of(2027, 1, 1, 8, 0, 0)).kind());
  }

  @Test
  void worksForAnyDayAndLeapDay() {
    Countdown clock = new Countdown(MonthDay.of(3, 1), 5);
    assertEquals(
        Countdown.Kind.COUNT, clock.poll(LocalDateTime.of(2028, 2, 29, 23, 59, 56)).kind());
    assertEquals(Countdown.Kind.NONE, clock.poll(LocalDateTime.of(2028, 2, 28, 23, 59, 56)).kind());
  }

  @Test
  void rejectsBadSeconds() {
    assertThrows(IllegalArgumentException.class, () -> Countdown.newYear(0));
    assertThrows(IllegalArgumentException.class, () -> Countdown.newYear(3601));
  }
}
