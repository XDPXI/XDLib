package dev.xdpxi.xdlib.dimension;

import dev.xdpxi.xdlib.api.v7.dimension.Dimension;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.DimensionType;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraftforge.common.DimensionManager;

/**
 * The world provider of every XDLib dimension on 1.12.2. Minecraft creates providers from a class,
 * so one class serves all dimensions. It finds its definition from the numeric dimension id that
 * {@link ForgeDimensionBackend} assigned.
 */
public final class XdWorldProvider extends WorldProvider {
  private ForgeDimensionBackend.Live live() {
    return ForgeDimensionBackend.liveFor(getDimension());
  }

  @Override
  protected void init() {
    ForgeDimensionBackend.Live l = live();
    if (l == null)
      throw new IllegalStateException("No XDLib dimension has the numeric id " + getDimension());
    Dimension d = l.nativeWorld(world.getSeed()).dimension();
    this.hasSkyLight = d.type.hasSkylight;
    this.nether = d.type.ultrawarm && d.type.hasCeiling;
    this.biomeProvider = new XdBiomeProvider(l.nativeWorld(world.getSeed()));
  }

  @Override
  public IChunkGenerator createChunkGenerator() {
    return new XdChunkGenerator(world, live().nativeWorld(world.getSeed()));
  }

  @Override
  public DimensionType getDimensionType() {
    return DimensionManager.getProviderType(getDimension());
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
  public BlockPos getSpawnPoint() {
    int[] sp = live().nativeWorld(world.getSeed()).findSpawn();
    return new BlockPos(sp[0], sp[1], sp[2]);
  }

  @Override
  public BlockPos getRandomizedSpawnPoint() {
    return getSpawnPoint();
  }

  @Override
  public float calculateCelestialAngle(long worldTime, float partialTicks) {
    Long fixed = live().def().time.fixedTime;
    return super.calculateCelestialAngle(
        fixed != null ? fixed.longValue() : worldTime, partialTicks);
  }

  /**
   * Vanilla keeps the chunks around the world spawn, which belongs to the overworld. This dimension
   * has its own spawn, so its spawn chunks stay when the dimension type asks to keep spawn loaded.
   */
  @Override
  public boolean canDropChunk(int x, int z) {
    if (!getDimensionType().shouldLoadSpawn()) return true;
    int[] sp = live().nativeWorld(world.getSeed()).findSpawn();
    return Math.abs(x - (sp[0] >> 4)) > 8 || Math.abs(z - (sp[2] >> 4)) > 8;
  }

  @Override
  public int getAverageGroundLevel() {
    return live().def().worldGen.fluids.seaLevel + 1;
  }
}
