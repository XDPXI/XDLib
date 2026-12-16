package dev.xdpxi.xdlib.dimension;

import java.util.OptionalLong;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.DimensionType;

/** Opens the protected constructor of the 1.16.5 dimension type. Plain data, codec unchanged. */
final class XdDimensionType extends DimensionType {
  XdDimensionType(
      OptionalLong fixedTime,
      boolean hasSkyLight,
      boolean hasCeiling,
      boolean ultraWarm,
      boolean natural,
      double coordinateScale,
      boolean piglinSafe,
      boolean bedWorks,
      boolean respawnAnchorWorks,
      boolean hasRaids,
      int logicalHeight,
      ResourceLocation infiniburn,
      ResourceLocation effects,
      float ambientLight) {
    super(
        fixedTime,
        hasSkyLight,
        hasCeiling,
        ultraWarm,
        natural,
        coordinateScale,
        piglinSafe,
        bedWorks,
        respawnAnchorWorks,
        hasRaids,
        logicalHeight,
        infiniburn,
        effects,
        ambientLight);
  }
}
