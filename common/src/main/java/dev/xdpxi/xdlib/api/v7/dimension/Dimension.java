package dev.xdpxi.xdlib.api.v7.dimension;

import dev.xdpxi.xdlib.api.v7.dimension.worldgen.WorldGen;
import dev.xdpxi.xdlib.api.v7.dimension.worldgen.WorldGenPreset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * A complete dimension definition. Build one with {@link Dimensions#create(String)}, then pass it
 * to {@link Dimensions#register(Dimension)}.
 *
 * <p>A built dimension is a snapshot. Treat it as read only. Public fields exist so the JSON codec
 * can fill them.
 */
public class Dimension {
  /** Version of the JSON layout. Raised when a change is not backward compatible. */
  public static final int SCHEMA = 1;

  public int schema = SCHEMA;
  public String id;
  public String displayName;
  public DimensionType type = DimensionType.of(DimensionType.Base.OVERWORLD);
  public SkySettings sky = new SkySettings();
  public TimeSettings time = new TimeSettings();
  public WeatherSettings weather = new WeatherSettings();
  public RespawnSettings respawn = new RespawnSettings();

  /** Per dimension game rules. Native backends only, see the docs. */
  public Map<String, String> gameRules = new LinkedHashMap<>();

  public WorldGen worldGen = WorldGen.preset(WorldGenPreset.OVERWORLD);

  /** Free form values for your own use. Saved and loaded with the dimension. */
  public Map<String, String> metadata = new LinkedHashMap<>();

  /** The dimension id. */
  public DimensionId id() {
    return DimensionId.of(id);
  }

  public String displayName() {
    return displayName != null ? displayName : id;
  }

  /** Serializes to JSON. */
  public String toJson() {
    return DimensionCodec.toJson(this);
  }

  /** Parses a dimension from JSON and validates it. */
  public static Dimension fromJson(String json) {
    DimensionCodec.Warnings w = new DimensionCodec.Warnings();
    Dimension d = DimensionCodec.fromJson(Dimension.class, json, w);
    return DimensionBuilder.finish(d, w.messages);
  }

  /** Deep copy. */
  public Dimension copy() {
    return DimensionCodec.copy(this, Dimension.class);
  }

  /** Fluent builder. */
  public static final class Builder extends DimensionBuilder {
    Builder(String id) {
      super(id);
    }

    public Builder displayName(String v) {
      d.displayName = v;
      return this;
    }

    /** Starts from the environment of an Overworld, Nether, End or custom dimension. */
    public Builder type(DimensionType.Base base) {
      d.type = DimensionType.of(base);
      return this;
    }

    public Builder type(DimensionType t) {
      d.type = t;
      return this;
    }

    public Builder type(Consumer<DimensionType> c) {
      c.accept(d.type);
      return this;
    }

    public Builder sky(Consumer<SkySettings> c) {
      c.accept(d.sky);
      return this;
    }

    public Builder time(Consumer<TimeSettings> c) {
      c.accept(d.time);
      return this;
    }

    public Builder weather(Consumer<WeatherSettings> c) {
      c.accept(d.weather);
      return this;
    }

    public Builder respawn(Consumer<RespawnSettings> c) {
      c.accept(d.respawn);
      return this;
    }

    public Builder worldGen(WorldGen g) {
      d.worldGen = g;
      return this;
    }

    public Builder worldGen(WorldGenPreset preset) {
      d.worldGen = WorldGen.preset(preset);
      return this;
    }

    /**
     * Sets a game rule for this dimension only. Value {@code "true"}, {@code "false"} or a number.
     */
    public Builder gameRule(String name, Object value) {
      d.gameRules.put(name, String.valueOf(value));
      return this;
    }

    public Builder metadata(String key, String value) {
      d.metadata.put(key, value);
      return this;
    }

    /** Validates and returns the dimension. Throws {@link DimensionException} on errors. */
    public Dimension build() {
      return finish(d, new ArrayList<String>());
    }
  }

  /** Result of {@link Dimensions#validate(Dimension)}. */
  public static final class Report {
    public final List<String> errors = new ArrayList<>();
    public final List<String> warnings = new ArrayList<>();

    public boolean ok() {
      return errors.isEmpty();
    }

    @Override
    public String toString() {
      return "errors=" + errors + " warnings=" + warnings;
    }
  }
}
