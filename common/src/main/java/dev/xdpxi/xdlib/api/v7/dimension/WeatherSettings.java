package dev.xdpxi.xdlib.api.v7.dimension;

/** Weather behavior of a dimension. */
public class WeatherSettings {
  public enum Behavior {
    /** Normal weather. */
    VANILLA,
    /** No rain, snow or storms. */
    CLEAR,
    /** Rain all the time. Native backends only. */
    RAIN,
    /** Thunderstorm all the time. Native backends only. */
    STORM
  }

  public Behavior behavior = Behavior.VANILLA;

  public WeatherSettings behavior(Behavior v) {
    behavior = v;
    return this;
  }

  public WeatherSettings clear() {
    behavior = Behavior.CLEAR;
    return this;
  }
}
