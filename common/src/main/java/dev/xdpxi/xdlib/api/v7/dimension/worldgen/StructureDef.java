package dev.xdpxi.xdlib.api.v7.dimension.worldgen;

import java.util.ArrayList;
import java.util.List;

/** A custom structure made from one or more templates, with vanilla style spread placement. */
public class StructureDef {
  public enum Adaptation {
    NONE,
    BEARD_THIN,
    BEARD_BOX,
    BURY
  }

  /** Id. Without a namespace it lives in the dimension's namespace. */
  public String id;

  /** Templates to pick from by weight. */
  public List<StructureTemplate> templates = new ArrayList<>();

  /** Average distance between structures, in chunks. Must be larger than {@link #separation}. */
  public int spacing = 24;

  /** Minimum distance between structures, in chunks. */
  public int separation = 8;

  /** Random salt. Null derives a stable value from the id. */
  public Integer salt;

  /** Chance that a spread slot holds a structure, 0 to 1. */
  public double frequency = 1.0;

  /** Biomes it can generate in. Empty means every biome of the dimension. */
  public List<String> biomes = new ArrayList<>();

  public GenerationStep step = GenerationStep.SURFACE_STRUCTURES;
  public Adaptation adaptation = Adaptation.BEARD_THIN;

  /** True: the structure sits on the terrain surface. False: it sits at {@link #startY}. */
  public boolean onSurface = true;

  /** Offset from the surface (onSurface) or absolute y (otherwise). */
  public int startY = 0;

  /** Native backends: lowest and highest y for the start. Null means no limit. */
  public Integer minY;

  public Integer maxY;

  /** Jigsaw reach from the start, in blocks. 7 to 128. */
  public int maxDistanceFromCenter = 80;

  public static StructureDef of(String id) {
    StructureDef s = new StructureDef();
    s.id = id;
    return s;
  }

  public StructureDef template(StructureTemplate t) {
    templates.add(t);
    return this;
  }

  public StructureDef templateFile(String path) {
    return template(StructureTemplate.ofFile(path));
  }

  public StructureDef templateResource(String path) {
    return template(StructureTemplate.ofResource(path));
  }

  public StructureDef spread(int spacing, int separation) {
    this.spacing = spacing;
    this.separation = separation;
    return this;
  }

  public StructureDef salt(int v) {
    salt = v;
    return this;
  }

  public StructureDef frequency(double v) {
    frequency = v;
    return this;
  }

  public StructureDef biomes(String... ids) {
    for (String s : ids) biomes.add(s);
    return this;
  }

  public StructureDef step(GenerationStep v) {
    step = v;
    return this;
  }

  public StructureDef adaptation(Adaptation v) {
    adaptation = v;
    return this;
  }

  public StructureDef surface(int offset) {
    onSurface = true;
    startY = offset;
    return this;
  }

  public StructureDef fixedY(int y) {
    onSurface = false;
    startY = y;
    return this;
  }

  public StructureDef yRange(Integer min, Integer max) {
    minY = min;
    maxY = max;
    return this;
  }
}
