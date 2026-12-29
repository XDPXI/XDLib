package dev.xdpxi.xdlib.api.v7.dimension.worldgen;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Blocks used for terrain layers. */
public class SurfaceConfig {
  /** Fills the terrain body. */
  public String stoneBlock = Blocks.STONE;

  /** Optional block for the deep part of the terrain, below {@link #deepslateY}. */
  public String deepBlock;

  public int deepslateY = 0;
  public String topBlock = Blocks.GRASS_BLOCK;
  public String fillerBlock = Blocks.DIRT;

  /** Block under the sea level instead of the top block, or null to keep the top block. */
  public String underwaterBlock = Blocks.GRAVEL;

  /** Thickness of the filler layer below the top block. */
  public int depth = 4;

  public boolean bedrockFloor = true;
  public boolean bedrockCeiling = false;

  /** Thickness of the bedrock layer. */
  public int bedrockThickness = 5;

  /** Ordered replacement rules. First match wins. */
  public List<SurfaceRule> rules = new ArrayList<>();

  public SurfaceConfig stoneBlock(String v) {
    stoneBlock = v;
    return this;
  }

  public SurfaceConfig deepBlock(String v, int belowY) {
    deepBlock = v;
    deepslateY = belowY;
    return this;
  }

  public SurfaceConfig topBlock(String v) {
    topBlock = v;
    return this;
  }

  public SurfaceConfig fillerBlock(String v) {
    fillerBlock = v;
    return this;
  }

  public SurfaceConfig underwaterBlock(String v) {
    underwaterBlock = v;
    return this;
  }

  public SurfaceConfig depth(int v) {
    depth = v;
    return this;
  }

  public SurfaceConfig bedrock(boolean floor, boolean ceiling) {
    bedrockFloor = floor;
    bedrockCeiling = ceiling;
    return this;
  }

  public SurfaceConfig rule(SurfaceRule r) {
    rules.add(r);
    return this;
  }

  public SurfaceConfig rule(Consumer<SurfaceRule> c) {
    SurfaceRule r = new SurfaceRule();
    c.accept(r);
    rules.add(r);
    return this;
  }
}
