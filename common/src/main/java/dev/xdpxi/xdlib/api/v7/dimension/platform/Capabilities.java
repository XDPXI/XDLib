package dev.xdpxi.xdlib.api.v7.dimension.platform;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/**
 * The features a {@link DimensionBackend} supports. Unsupported settings are reported, not hidden.
 */
public final class Capabilities {
  /** Single features that differ between platforms. */
  public enum Feature {
    /** Dimension exists as a live world right after registration, without a restart. */
    LIVE_CREATION,
    /** Perlin, simplex, value, ridged and billow noise with exact algorithms. */
    ALL_NOISE_TYPES,
    /** Real custom biomes with own colors, spawns and features. */
    CUSTOM_BIOMES,
    /** Choose which vanilla structures generate, one by one. */
    SELECTIVE_VANILLA_STRUCTURES,
    /** Custom jigsaw or template structures. */
    CUSTOM_STRUCTURES,
    /** Custom height range below -64 or above 320, in any dimension. */
    CUSTOM_HEIGHT,
    /** Nether portal coordinate scale. */
    COORDINATE_SCALE,
    /** Sky effects and ambient light. */
    SKY_EFFECTS,
    /** Per dimension game rules. */
    DIMENSION_GAME_RULES,
    /** Day speed, daylight cycle switch, forced rain and storms. */
    TIME_AND_WEATHER_CONTROL,
    /** Chunk generation may run on several threads. */
    MULTITHREADED_GENERATION,
    /** The platform can unload and reload the dimension at run time. */
    UNLOAD
  }

  private final Set<Feature> features;
  private final String note;

  public Capabilities(Set<Feature> features, String note) {
    this.features =
        Collections.unmodifiableSet(
            EnumSet.copyOf(features.isEmpty() ? EnumSet.noneOf(Feature.class) : features));
    this.note = note;
  }

  public static Capabilities none(String note) {
    return new Capabilities(EnumSet.noneOf(Feature.class), note);
  }

  public boolean supports(Feature f) {
    return features.contains(f);
  }

  public Set<Feature> features() {
    return features;
  }

  /** Short text on limits, for logs. */
  public String note() {
    return note;
  }

  @Override
  public String toString() {
    return features.toString();
  }
}
