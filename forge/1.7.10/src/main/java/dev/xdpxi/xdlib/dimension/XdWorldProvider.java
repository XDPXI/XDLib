package dev.xdpxi.xdlib.dimension;

import dev.xdpxi.xdlib.api.v7.dimension.Dimension;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.chunk.IChunkProvider;

/**
 * The world provider of every XDLib dimension on 1.7.10. Minecraft creates providers from a class,
 * so one class serves all dimensions. It finds its definition from the numeric dimension id that
 * {@link ForgeDimensionBackend} assigned.
 */
public final class XdWorldProvider extends WorldProvider {
  private ForgeDimensionBackend.Live live() {
    return ForgeDimensionBackend.liveFor(dimensionId);
  }

  @Override
  protected void registerWorldChunkManager() {
    ForgeDimensionBackend.Live l = live();
    if (l == null)
      throw new IllegalStateException("No XDLib dimension has the numeric id " + dimensionId);
    Dimension d = l.def();
    this.hasNoSky = !d.type.hasSkylight;
    this.isHellWorld = d.type.ultrawarm && d.type.hasCeiling;
    this.worldChunkMgr = new XdBiomeManager(l.nativeWorld(worldObj.getSeed()));
  }

  @Override
  public IChunkProvider createChunkGenerator() {
    return new XdChunkProvider(worldObj, live().nativeWorld(worldObj.getSeed()));
  }

  @Override
  public String getDimensionName() {
    return live() == null ? "XDLib" : live().def().displayName();
  }

  @Override
  public boolean isSurfaceWorld() {
    return live().def().type.natural;
  }

  @Override
  public double getMovementFactor() {
    return live().def().type.coordinateScale;
  }

  @Override
  public boolean canRespawnHere() {
    return false; // Players respawn in the overworld.
  }

  @Override
  public ChunkCoordinates getSpawnPoint() {
    int[] sp = live().nativeWorld(worldObj.getSeed()).findSpawn();
    return new ChunkCoordinates(sp[0], sp[1], sp[2]);
  }

  @Override
  public ChunkCoordinates getRandomizedSpawnPoint() {
    return getSpawnPoint();
  }

  @Override
  public float calculateCelestialAngle(long worldTime, float partialTicks) {
    Long fixed = live().def().time.fixedTime;
    return super.calculateCelestialAngle(
        fixed != null ? fixed.longValue() : worldTime, partialTicks);
  }

  @Override
  public int getAverageGroundLevel() {
    return live().def().worldGen.fluids.seaLevel + 1;
  }
}
