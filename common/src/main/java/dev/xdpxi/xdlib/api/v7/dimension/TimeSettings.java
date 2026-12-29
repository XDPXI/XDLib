package dev.xdpxi.xdlib.api.v7.dimension;

/** Time of day behavior of a dimension. */
public class TimeSettings {
  /** Locks the time of day to this tick (0 to 24000), or null for a normal day cycle. */
  public Long fixedTime;

  /** Time of day when the dimension is first created. Null keeps the default. */
  public Long startTime;

  /** Native backends: false stops the day cycle. */
  public boolean daylightCycle = true;

  /** Native backends: day speed. 2 makes days twice as fast, 0.5 half as fast. */
  public double timeSpeed = 1.0;

  public TimeSettings fixedTime(Long v) {
    fixedTime = v;
    return this;
  }

  public TimeSettings startTime(Long v) {
    startTime = v;
    return this;
  }

  public TimeSettings daylightCycle(boolean v) {
    daylightCycle = v;
    return this;
  }

  public TimeSettings timeSpeed(double v) {
    timeSpeed = v;
    return this;
  }

  /** Always day. */
  public TimeSettings alwaysDay() {
    fixedTime = 6000L;
    return this;
  }

  /** Always night. */
  public TimeSettings alwaysNight() {
    fixedTime = 18000L;
    return this;
  }
}
