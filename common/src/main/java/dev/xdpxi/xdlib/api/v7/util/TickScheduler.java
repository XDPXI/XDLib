package dev.xdpxi.xdlib.api.v7.util;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Runs tasks every N ticks from one tick listener. Call {@link #tick} once per game tick.
 *
 * <pre>{@code
 * TickScheduler scheduler = new TickScheduler();
 * scheduler.every(20, () -> everySecond(server));
 * scheduler.every(20 * 60, () -> everyMinute(server));
 * ServerTickEvents.END_SERVER_TICK.register(s -> scheduler.tick());
 * }</pre>
 *
 * <p>Tasks run on the thread that calls {@link #tick}, in the order they were added. Add tasks
 * before the first tick. A task that throws does not stop the others, and its error is passed to
 * the error handler.
 */
public final class TickScheduler {
  private static final class Task {
    private final int period;
    private final Runnable action;

    private Task(int period, Runnable action) {
      this.period = period;
      this.action = action;
    }
  }

  private final List<Task> tasks = new ArrayList<>();
  private final java.util.function.Consumer<Throwable> onError;
  private long ticks;

  /** A scheduler that ignores task errors. */
  public TickScheduler() {
    this(error -> {});
  }

  /**
   * @param onError receives every exception that a task throws, for example to log it
   */
  public TickScheduler(java.util.function.Consumer<Throwable> onError) {
    this.onError = Objects.requireNonNull(onError, "onError");
  }

  /**
   * Adds a task that runs on every {@code period}th tick.
   *
   * @throws IllegalArgumentException when {@code period} is less than 1
   */
  public TickScheduler every(int period, Runnable action) {
    if (period < 1) {
      throw new IllegalArgumentException("period must be at least 1: " + period);
    }
    tasks.add(new Task(period, Objects.requireNonNull(action, "action")));
    return this;
  }

  /** Counts one tick and runs the tasks that are due. */
  public void tick() {
    ticks++;
    for (Task task : tasks) {
      if (ticks % task.period == 0) {
        try {
          task.action.run();
        } catch (RuntimeException e) {
          onError.accept(e);
        }
      }
    }
  }
}
