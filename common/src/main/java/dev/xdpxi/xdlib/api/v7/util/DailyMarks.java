package dev.xdpxi.xdlib.api.v7.util;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

/**
 * Names for "already done today" marks that are kept as plain strings, for example Minecraft entity
 * command tags. A mark looks like {@code prefix_kind_2026-12-25}. The date in the name makes a mark
 * stale on the next day, so {@link #stale} finds the ones to remove.
 *
 * <pre>{@code
 * DailyMarks marks = new DailyMarks("mymod");
 * String tag = marks.mark("gift", today); // mymod_gift_2026-12-25
 * }</pre>
 */
public final class DailyMarks {
  private final String prefix;

  /**
   * @param prefix start of every mark, normally the mod id. Must not be empty.
   */
  public DailyMarks(String prefix) {
    Objects.requireNonNull(prefix, "prefix");
    if (prefix.isEmpty()) {
      throw new IllegalArgumentException("prefix must not be empty");
    }
    this.prefix = prefix + "_";
  }

  /** The mark for {@code kind} on {@code date}. */
  public String mark(String kind, LocalDate date) {
    return prefix
        + Objects.requireNonNull(kind, "kind")
        + "_"
        + Objects.requireNonNull(date, "date");
  }

  /** True when {@code tag} has this prefix and ends in a date, so it was made by {@link #mark}. */
  public boolean isMark(String tag) {
    return dateOf(tag) != null;
  }

  /** The date in a mark made by this instance, or null when {@code tag} is not one. */
  public LocalDate dateOf(String tag) {
    if (tag == null || !tag.startsWith(prefix) || tag.length() < prefix.length() + 12) {
      return null;
    }
    try {
      return LocalDate.parse(tag.substring(tag.length() - 10));
    } catch (DateTimeParseException e) {
      return null;
    }
  }

  /**
   * The marks in {@code tags} that were made by this instance for a day other than {@code today}.
   */
  public List<String> stale(Collection<String> tags, LocalDate today) {
    List<String> result = new ArrayList<>();
    for (String tag : tags) {
      LocalDate date = dateOf(tag);
      if (date != null && !date.equals(today)) {
        result.add(tag);
      }
    }
    return result;
  }
}
