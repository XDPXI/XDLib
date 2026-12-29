package dev.xdpxi.xdlib.api.v7.dimension.worldgen;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Terrain noise: the layers, the overall scale and amplitude, and the terrain shape. */
public class NoiseConfig {
  public TerrainShape shape = TerrainShape.SURFACE;
  public List<NoiseLayer> layers = new ArrayList<>();

  /** Stretches all horizontal features. 2 makes every feature twice as wide. */
  public double scale = 1.0;

  /** Height in blocks that a combined noise value of 1 moves the surface. */
  public double amplitude = 40.0;

  /** Surface height in blocks when the noise is 0. */
  public double baseHeight = 64.0;

  /** Blocks per density step. Small values make steep cliffs. Large values make gentle slopes. */
  public double smoothing = 24.0;

  /** Optional curve that reshapes the combined noise. Sorted by input. Empty means linear. */
  public List<ProfilePoint> profile = new ArrayList<>();

  /** Lowest allowed surface height, or null. */
  public Double minHeight;

  /** Highest allowed surface height, or null. */
  public Double maxHeight;

  /** ISLANDS only: noise value above which an island exists. */
  public double islandThreshold = 0.1;

  /** ISLANDS only: vertical centre of the islands. */
  public double islandCenterY = 64.0;

  /** ISLANDS only: half thickness of an island at its centre, in blocks. */
  public double islandThickness = 24.0;

  /** CAVERN only: height of the floor above the dimension bottom. */
  public double floorHeight = 32.0;

  /** CAVERN only: distance of the ceiling below the dimension top. */
  public double ceilingDepth = 32.0;

  public NoiseConfig() {
    layers.add(NoiseLayer.of(NoiseType.PERLIN, 0.008, 1.0));
  }

  public NoiseConfig shape(TerrainShape v) {
    shape = v;
    return this;
  }

  public NoiseConfig scale(double v) {
    scale = v;
    return this;
  }

  public NoiseConfig amplitude(double v) {
    amplitude = v;
    return this;
  }

  public NoiseConfig baseHeight(double v) {
    baseHeight = v;
    return this;
  }

  public NoiseConfig smoothing(double v) {
    smoothing = v;
    return this;
  }

  public NoiseConfig heightLimits(double min, double max) {
    minHeight = min;
    maxHeight = max;
    return this;
  }

  /** Replaces all layers with the given ones. */
  public NoiseConfig layers(NoiseLayer... v) {
    layers = new ArrayList<>();
    for (NoiseLayer l : v) layers.add(l);
    return this;
  }

  /** Adds a layer and lets you configure it. */
  public NoiseConfig layer(Consumer<NoiseLayer> c) {
    NoiseLayer l = new NoiseLayer();
    c.accept(l);
    layers.add(l);
    return this;
  }

  public NoiseConfig addLayer(NoiseLayer l) {
    layers.add(l);
    return this;
  }

  /** Edits the first layer. Handy when you only tweak the default layer. */
  public NoiseConfig baseLayer(Consumer<NoiseLayer> c) {
    if (layers.isEmpty()) layers.add(new NoiseLayer());
    c.accept(layers.get(0));
    return this;
  }

  public NoiseConfig profile(ProfilePoint... points) {
    profile = new ArrayList<>();
    for (ProfilePoint p : points) profile.add(p);
    return this;
  }

  public NoiseConfig islands(double threshold, double centerY, double thickness) {
    shape = TerrainShape.ISLANDS;
    islandThreshold = threshold;
    islandCenterY = centerY;
    islandThickness = thickness;
    return this;
  }

  public NoiseConfig cavern(double floorHeight, double ceilingDepth) {
    shape = TerrainShape.CAVERN;
    this.floorHeight = floorHeight;
    this.ceilingDepth = ceilingDepth;
    return this;
  }
}
