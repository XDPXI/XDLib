package dev.xdpxi.xdlib.api.v7.dimension;

/**
 * Sky and fog colors, applied to every biome of the dimension that does not set its own. Colors are
 * RGB integers, such as {@code 0x78A7FF}. Null keeps the vanilla default.
 */
public class SkySettings {
  public Integer skyColor;
  public Integer fogColor;
  public Integer waterColor;
  public Integer waterFogColor;

  public SkySettings sky(int rgb) {
    skyColor = rgb;
    return this;
  }

  public SkySettings fog(int rgb) {
    fogColor = rgb;
    return this;
  }

  public SkySettings water(int rgb) {
    waterColor = rgb;
    return this;
  }

  public SkySettings waterFog(int rgb) {
    waterFogColor = rgb;
    return this;
  }
}
