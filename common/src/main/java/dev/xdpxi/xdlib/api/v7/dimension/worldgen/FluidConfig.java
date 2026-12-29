package dev.xdpxi.xdlib.api.v7.dimension.worldgen;

/** Sea and underground fluid settings. */
public class FluidConfig {
  /** Fluid that fills terrain below the sea level, such as water or lava. */
  public String seaFluid = Blocks.WATER;

  /** World y of the sea surface. */
  public int seaLevel = 63;

  /** Fluid for the deep underground pools. Used by the native (Bukkit) generator. */
  public String deepFluid = Blocks.LAVA;

  /** Caves below this y fill with {@link #deepFluid}. Use a very low value to disable. */
  public int deepFluidLevel = -54;

  public FluidConfig seaFluid(String v) {
    seaFluid = v;
    return this;
  }

  public FluidConfig seaLevel(int v) {
    seaLevel = v;
    return this;
  }

  public FluidConfig deepFluid(String v, int belowY) {
    deepFluid = v;
    deepFluidLevel = belowY;
    return this;
  }

  public FluidConfig lava(int seaLevel) {
    seaFluid = Blocks.LAVA;
    this.seaLevel = seaLevel;
    return this;
  }
}
