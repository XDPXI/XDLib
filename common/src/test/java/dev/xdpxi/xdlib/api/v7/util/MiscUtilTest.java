package dev.xdpxi.xdlib.api.v7.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class MiscUtilTest {
  @Test
  void dailyMarksRoundTrip() {
    DailyMarks marks = new DailyMarks("mod");
    LocalDate today = LocalDate.of(2026, 12, 25);
    String tag = marks.mark("gift", today);
    assertEquals("mod_gift_2026-12-25", tag);
    assertTrue(marks.isMark(tag));
    assertEquals(today, marks.dateOf(tag));
  }

  @Test
  void dailyMarksFindStaleOnly() {
    DailyMarks marks = new DailyMarks("mod");
    LocalDate today = LocalDate.of(2026, 12, 25);
    String old = marks.mark("show", today.minusDays(1));
    assertEquals(
        Collections.singletonList(old),
        marks.stale(
            Arrays.asList(
                old,
                marks.mark("gift", today),
                "other_gift_2020-01-01",
                "mod_x",
                "mod__2026-12-25"),
            today));
  }

  @Test
  void dailyMarksRejectBadInput() {
    DailyMarks marks = new DailyMarks("mod");
    assertFalse(marks.isMark(null));
    assertFalse(marks.isMark("mod_gift_notadate!"));
    assertNull(marks.dateOf("mod_gift_2026-13-45"));
    assertThrows(IllegalArgumentException.class, () -> new DailyMarks(""));
  }

  @Test
  void compassDirections() {
    assertEquals("east", Compass.direction(5, 0));
    assertEquals("south", Compass.direction(0, 5));
    assertEquals("west", Compass.direction(-5, 0));
    assertEquals("north", Compass.direction(0, -5));
    assertEquals("north-east", Compass.direction(10, -10));
    assertEquals("about 28 blocks north-east", Compass.describe(20, -20));
  }

  @Test
  void towardWhiteKeepsAlphaAndClamps() {
    assertEquals(0x80FFFFFF, Colors.towardWhite(0x80FFFFFF, 70));
    assertEquals(0xFF000000 | (178 << 16) | (178 << 8) | 178, Colors.towardWhite(0xFF000000, 70));
    assertEquals(0xFF123456, Colors.towardWhite(0xFF123456, 0));
    assertEquals(0xFFFFFFFF, Colors.towardWhite(0xFF123456, 500));
  }

  @Test
  void timedCacheReusesUntilInvalidated() {
    AtomicInteger calls = new AtomicInteger();
    TimedCache<Integer> cache = new TimedCache<>(calls::incrementAndGet, 60_000);
    assertEquals(1, (int) cache.get());
    assertEquals(1, (int) cache.get());
    cache.invalidate();
    assertEquals(2, (int) cache.get());
  }

  @Test
  void timedCacheWithZeroTtlNeverReuses() {
    AtomicInteger calls = new AtomicInteger();
    TimedCache<Integer> off = new TimedCache<>(calls::incrementAndGet, 0);
    off.get();
    try {
      Thread.sleep(2);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
    off.get();
    assertEquals(2, calls.get());
  }

  @Test
  void tickSchedulerRunsOnPeriod() {
    AtomicInteger fast = new AtomicInteger();
    AtomicInteger slow = new AtomicInteger();
    AtomicInteger errors = new AtomicInteger();
    TickScheduler s = new TickScheduler(e -> errors.incrementAndGet());
    s.every(2, fast::incrementAndGet)
        .every(5, slow::incrementAndGet)
        .every(
            1,
            () -> {
              throw new IllegalStateException("boom");
            });
    for (int i = 0; i < 10; i++) {
      s.tick();
    }
    assertEquals(5, fast.get());
    assertEquals(2, slow.get());
    assertEquals(10, errors.get());
    assertThrows(IllegalArgumentException.class, () -> s.every(0, () -> {}));
  }
}
