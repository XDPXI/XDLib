package dev.xdpxi.xdlib.api.v7.dimension;

import dev.xdpxi.xdlib.api.v7.dimension.worldgen.*;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/** Checks a {@link Dimension} and resolves relative ids. */
public final class DimensionValidator {
  private static final Pattern RULE_NAME = Pattern.compile("[a-zA-Z][a-zA-Z0-9_]*");

  private DimensionValidator() {}

  /** Returns every problem found. Never throws for bad content. */
  public static Dimension.Report validate(Dimension d) {
    Dimension.Report r = new Dimension.Report();
    if (d == null) {
      r.errors.add("dimension is null");
      return r;
    }
    try {
      DimensionId id = DimensionId.of(d.id);
      if (id.namespace().equals("minecraft"))
        r.errors.add("id: namespace 'minecraft' is reserved, use your own namespace");
    } catch (DimensionException e) {
      r.errors.add("id: " + e.getMessage());
      return r;
    }
    if (d.schema > Dimension.SCHEMA)
      r.warnings.add(
          "schema " + d.schema + " is newer than this library supports (" + Dimension.SCHEMA + ")");
    if (d.type == null || d.worldGen == null) {
      r.errors.add("type and worldGen must be set");
      return r;
    }
    type(d.type, r);
    WorldGen g = d.worldGen;
    if (g.noise == null
        || g.surface == null
        || g.caves == null
        || g.fluids == null
        || g.biomes == null
        || g.features == null
        || g.structures == null) {
      r.errors.add("worldGen: every section must be set");
      return r;
    }
    noise(g.noise, r);
    surface("worldGen.surface", g.surface, r);
    caves(g.caves, r);
    fluids(g.fluids, r);
    Set<String> biomeIds = biomes(g.biomes, r);
    features("worldGen.features", g.features.features, biomeIds, r);
    structures(g.structures, biomeIds, r);
    if (d.time != null) {
      if (d.time.fixedTime != null && (d.time.fixedTime < 0 || d.time.fixedTime > 24000))
        r.errors.add("time.fixedTime must be 0 to 24000");
      if (d.time.timeSpeed <= 0 || d.time.timeSpeed > 100)
        r.errors.add("time.timeSpeed must be above 0 and at most 100");
    }
    if (d.respawn != null
        && d.respawn.respawnDimension != null
        && !DimensionId.isValid(d.respawn.respawnDimension))
      r.errors.add("respawn.respawnDimension is not a valid id");
    if (d.gameRules != null) {
      for (Map.Entry<String, String> e : d.gameRules.entrySet()) {
        String v = e.getValue();
        if (!RULE_NAME.matcher(e.getKey()).matches())
          r.errors.add("gameRules: invalid rule name '" + e.getKey() + "'");
        else if (v == null || !(v.equals("true") || v.equals("false") || v.matches("-?\\d+")))
          r.errors.add("gameRules." + e.getKey() + " must be true, false or an integer");
      }
    }
    return r;
  }

  private static void type(DimensionType t, Dimension.Report r) {
    if (t.height < 16 || t.height > 4064 || t.height % 16 != 0)
      r.errors.add("type.height must be a multiple of 16 from 16 to 4064");
    if (t.minY % 16 != 0 || t.minY < -2032 || t.minY > 2016)
      r.errors.add("type.minY must be a multiple of 16 from -2032 to 2016");
    if (t.minY + t.height > 2032) r.errors.add("type.minY + type.height must not exceed 2032");
    if (t.logicalHeight < 0 || t.logicalHeight > t.height)
      r.errors.add("type.logicalHeight must be from 0 to type.height");
    if (!(t.coordinateScale >= 0.00001 && t.coordinateScale <= 30000000))
      r.errors.add("type.coordinateScale must be from 0.00001 to 30000000");
    if (!(t.ambientLight >= 0 && t.ambientLight <= 1))
      r.errors.add("type.ambientLight must be from 0 to 1");
    if (t.monsterSpawnLightLevel < 0 || t.monsterSpawnLightLevel > 15)
      r.errors.add("type.monsterSpawnLightLevel must be from 0 to 15");
    if (t.monsterSpawnBlockLightLimit < 0 || t.monsterSpawnBlockLightLimit > 15)
      r.errors.add("type.monsterSpawnBlockLightLimit must be from 0 to 15");
    if (t.effects == null || !DimensionId.isValid(t.effects))
      r.errors.add("type.effects is not a valid id");
    if (t.infiniburn == null) r.errors.add("type.infiniburn must be set");
  }

  private static void noise(NoiseConfig n, Dimension.Report r) {
    if (n.layers == null || n.layers.isEmpty() || n.layers.size() > 16)
      r.errors.add("noise.layers must hold 1 to 16 layers");
    else {
      for (int i = 0; i < n.layers.size(); i++) {
        NoiseLayer l = n.layers.get(i);
        String p = "noise.layers[" + i + "]";
        if (l.type == null || l.op == null) r.errors.add(p + ": type and op must be set");
        if (!(l.frequency > 0 && l.frequency <= 1))
          r.errors.add(p + ".frequency must be in (0, 1]");
        if (l.octaves < 1 || l.octaves > 16) r.errors.add(p + ".octaves must be 1 to 16");
        if (!(l.persistence > 0 && l.persistence <= 2))
          r.errors.add(p + ".persistence must be in (0, 2]");
        if (!(l.lacunarity > 1 && l.lacunarity <= 8))
          r.errors.add(p + ".lacunarity must be in (1, 8]");
        if (l.yScale < 0 || l.yScale > 16) r.errors.add(p + ".yScale must be 0 to 16");
        if (l.min != null && l.max != null && l.min > l.max) r.errors.add(p + ": min is above max");
        if (l.type == NoiseType.SIMPLEX || l.type == NoiseType.VALUE)
          r.warnings.add(
              p
                  + ": "
                  + l.type
                  + " noise is exact on native backends. Datapack backends approximate it with Perlin.");
        if (l.lacunarity != 2.0) r.warnings.add(p + ": datapack backends always use lacunarity 2.");
      }
    }
    if (!(n.scale > 0 && n.scale <= 1000)) r.errors.add("noise.scale must be in (0, 1000]");
    if (!(n.smoothing > 0 && n.smoothing <= 4096))
      r.errors.add("noise.smoothing must be in (0, 4096]");
    if (Math.abs(n.amplitude) > 4096) r.errors.add("noise.amplitude must be within +-4096");
    if (n.shape == null) r.errors.add("noise.shape must be set");
    if (n.minHeight != null && n.maxHeight != null && n.minHeight > n.maxHeight)
      r.errors.add("noise.minHeight is above noise.maxHeight");
    if (n.profile != null) {
      for (int i = 1; i < n.profile.size(); i++)
        if (n.profile.get(i).input <= n.profile.get(i - 1).input)
          r.errors.add("noise.profile must have strictly rising input values");
    }
  }

  private static void block(String path, String b, Dimension.Report r) {
    if (b == null || !BlockSpec.isValid(b)) r.errors.add(path + ": invalid block '" + b + "'");
  }

  private static void surface(String p, SurfaceConfig s, Dimension.Report r) {
    block(p + ".stoneBlock", s.stoneBlock, r);
    block(p + ".topBlock", s.topBlock, r);
    block(p + ".fillerBlock", s.fillerBlock, r);
    if (s.deepBlock != null) block(p + ".deepBlock", s.deepBlock, r);
    if (s.underwaterBlock != null) block(p + ".underwaterBlock", s.underwaterBlock, r);
    if (s.depth < 1 || s.depth > 64) r.errors.add(p + ".depth must be 1 to 64");
    if (s.bedrockThickness < 1 || s.bedrockThickness > 16)
      r.errors.add(p + ".bedrockThickness must be 1 to 16");
    if (s.rules != null) {
      for (int i = 0; i < s.rules.size(); i++) {
        SurfaceRule u = s.rules.get(i);
        block(p + ".rules[" + i + "].block", u.block, r);
        if (u.minY != null && u.maxY != null && u.minY > u.maxY)
          r.errors.add(p + ".rules[" + i + "]: minY is above maxY");
        if (u.useNoise && !(u.noiseFrequency > 0 && u.noiseMin <= u.noiseMax))
          r.errors.add(p + ".rules[" + i + "]: bad noise range");
      }
    }
  }

  private static void caves(CaveConfig c, Dimension.Report r) {
    if (!c.enabled) return;
    if (!(c.frequency > 0 && c.frequency <= 1)) r.errors.add("caves.frequency must be in (0, 1]");
    if (c.threshold < -1 || c.threshold > 1) r.errors.add("caves.threshold must be -1 to 1");
    if (c.verticalScale <= 0) r.errors.add("caves.verticalScale must be above 0");
    if (c.minY >= c.maxY) r.errors.add("caves.minY must be below caves.maxY");
  }

  private static void fluids(FluidConfig f, Dimension.Report r) {
    block("fluids.seaFluid", f.seaFluid, r);
    block("fluids.deepFluid", f.deepFluid, r);
  }

  private static Set<String> biomes(BiomeConfig b, Dimension.Report r) {
    Set<String> ids = new HashSet<>();
    if (b.biomes == null || b.biomes.isEmpty()) {
      r.errors.add("biomes: at least one biome is required");
      return ids;
    }
    if (!(b.climateScale > 0 && b.climateScale <= 1000))
      r.errors.add("biomes.climateScale must be in (0, 1000]");
    if (!(b.climateFrequency > 0 && b.climateFrequency <= 1))
      r.errors.add("biomes.climateFrequency must be in (0, 1]");
    for (int i = 0; i < b.biomes.size(); i++) {
      BiomeDef d = b.biomes.get(i);
      String p = "biomes[" + i + "]";
      if (d.id == null || !DimensionId.isValid(d.id)) {
        r.errors.add(p + ".id is not a valid id");
        continue;
      }
      if (!ids.add(d.id)) r.errors.add(p + ": duplicate biome id '" + d.id + "'");
      if (d.visualBiome == null || !DimensionId.isValid(d.visualBiome))
        r.errors.add(p + ".visualBiome is not a valid id");
      if (d.downfall < 0 || d.downfall > 1) r.errors.add(p + ".downfall must be 0 to 1");
      range(p + ".temperatureRange", d.temperatureRange, r);
      range(p + ".humidityRange", d.humidityRange, r);
      range(p + ".continentalnessRange", d.continentalnessRange, r);
      range(p + ".erosionRange", d.erosionRange, r);
      range(p + ".weirdnessRange", d.weirdnessRange, r);
      if (d.surface != null) surface(p + ".surface", d.surface, r);
      if (d.features != null) features(p + ".features", d.features.features, null, r);
      if (d.spawns != null)
        for (SpawnEntry s : d.spawns) {
          if (!DimensionId.isValid(s.entity)) r.errors.add(p + ": invalid spawn entity");
          if (s.weight < 1 || s.minGroup < 1 || s.maxGroup < s.minGroup)
            r.errors.add(p + ": invalid spawn weight or group size");
        }
    }
    return ids;
  }

  private static void range(String p, ClimateRange c, Dimension.Report r) {
    if (c == null) r.errors.add(p + " must be set");
    else if (c.min > c.max || c.min < -2 || c.max > 2) r.errors.add(p + " is out of range");
  }

  private static void features(
      String p, List<FeatureDef> list, Set<String> biomeIds, Dimension.Report r) {
    if (list == null) {
      r.errors.add(p + " must be set");
      return;
    }
    Set<String> names = new HashSet<>();
    for (int i = 0; i < list.size(); i++) {
      FeatureDef f = list.get(i);
      String q = p + "[" + i + "]";
      if (f.kind == null || f.placement == null) {
        r.errors.add(q + ": kind and placement must be set");
        continue;
      }
      if (f.name != null && !f.name.matches("[a-z0-9_./-]+"))
        r.errors.add(q + ".name must match [a-z0-9_./-]+");
      if (f.name != null && !names.add(f.name))
        r.errors.add(q + ": duplicate name '" + f.name + "'");
      Placement pl = f.placement;
      if (pl.count < 0 || (pl.countMax != null && pl.countMax < pl.count))
        r.errors.add(q + ".placement: bad count");
      if (pl.rarity < 0) r.errors.add(q + ".placement.rarity must be 0 or more");
      if (pl.mode == Placement.Mode.HEIGHT_RANGE && pl.minY > pl.maxY)
        r.errors.add(q + ".placement: minY is above maxY");
      switch (f.kind) {
        case TREE:
          block(q + ".trunkBlock", f.trunkBlock, r);
          block(q + ".leavesBlock", f.leavesBlock, r);
          if (f.minHeight < 1 || f.maxHeight < f.minHeight || f.maxHeight > 32)
            r.errors.add(q + ": tree height must satisfy 1 <= min <= max <= 32");
          if (f.foliageRadius < 0 || f.foliageRadius > 8)
            r.errors.add(q + ".foliageRadius must be 0 to 8");
          break;
        case ORE:
          block(q + ".block", f.block, r);
          if (f.deepBlock != null) block(q + ".deepBlock", f.deepBlock, r);
          if (f.size < 1 || f.size > 64) r.errors.add(q + ".size must be 1 to 64");
          if (f.airExposureDiscard < 0 || f.airExposureDiscard > 1)
            r.errors.add(q + ".airExposureDiscard must be 0 to 1");
          if (f.replaces != null) for (String s : f.replaces) block(q + ".replaces", s, r);
          break;
        case PATCH:
          block(q + ".block", f.block, r);
          if (f.size < 1 || f.size > 256) r.errors.add(q + ".size must be 1 to 256");
          if (f.spread < 0 || f.spread > 16) r.errors.add(q + ".spread must be 0 to 16");
          break;
        case LAKE:
        case SPRING:
          block(q + ".block", f.block, r);
          break;
        case VANILLA:
          if (f.placedFeature == null || !DimensionId.isValid(f.placedFeature))
            r.errors.add(q + ".placedFeature is not a valid id");
          break;
        case CUSTOM:
          if (f.configuredType == null || !DimensionId.isValid(f.configuredType))
            r.errors.add(q + ".configuredType is not a valid id");
          if (f.name == null) r.errors.add(q + ".name is required for custom features");
          break;
        default:
          break;
      }
      if (biomeIds != null && f.biomes != null)
        for (String b : f.biomes)
          if (!biomeIds.contains(b) && !biomeIds.contains(local(b, biomeIds)))
            r.errors.add(q + ": unknown biome '" + b + "'");
    }
  }

  /** An unqualified id never matches directly, so try the id as a biome name in the set. */
  private static String local(String id, Set<String> ids) {
    return id;
  }

  private static void structures(StructuresConfig s, Set<String> biomeIds, Dimension.Report r) {
    if (s.vanilla == null || s.custom == null) {
      r.errors.add("structures must be set");
      return;
    }
    for (String v : s.vanilla)
      if (!DimensionId.isValid(v)) r.errors.add("structures.vanilla: invalid id '" + v + "'");
    Set<String> seen = new HashSet<>();
    for (int i = 0; i < s.custom.size(); i++) {
      StructureDef d = s.custom.get(i);
      String p = "structures.custom[" + i + "]";
      if (d.id == null || !DimensionId.isValid(d.id)) {
        r.errors.add(p + ".id is not a valid id");
        continue;
      }
      if (!seen.add(d.id)) r.errors.add(p + ": duplicate id '" + d.id + "'");
      if (d.templates == null || d.templates.isEmpty()) r.errors.add(p + ": needs a template");
      else
        for (StructureTemplate t : d.templates) {
          if (!t.hasSource()) r.errors.add(p + ": a template has no file, resource or bytes");
          if (t.weight < 1) r.errors.add(p + ": template weight must be 1 or more");
        }
      if (d.spacing < 1 || d.spacing > 4096) r.errors.add(p + ".spacing must be 1 to 4096");
      if (d.separation < 0 || d.separation >= d.spacing)
        r.errors.add(p + ".separation must be 0 or more and below spacing");
      if (!(d.frequency >= 0 && d.frequency <= 1)) r.errors.add(p + ".frequency must be 0 to 1");
      if (d.maxDistanceFromCenter < 1 || d.maxDistanceFromCenter > 128)
        r.errors.add(p + ".maxDistanceFromCenter must be 1 to 128");
      if (d.minY != null && d.maxY != null && d.minY > d.maxY)
        r.errors.add(p + ": minY is above maxY");
    }
  }

  // ---- normalize ----

  /** Returns a deep copy where relative biome and structure ids are resolved to full ids. */
  public static Dimension normalize(Dimension in) {
    Dimension d = in.copy();
    DimensionId id = DimensionId.of(d.id);
    d.schema = Dimension.SCHEMA;
    Set<String> local = new HashSet<>();
    for (BiomeDef b : d.worldGen.biomes.biomes) {
      if (b.id.indexOf(':') < 0) local.add(b.id);
    }
    for (BiomeDef b : d.worldGen.biomes.biomes) b.id = resolve(id, b.id);
    resolveFeatureBiomes(id, local, d.worldGen.features.features);
    for (BiomeDef b : d.worldGen.biomes.biomes) {
      if (b.features != null) resolveFeatureBiomes(id, local, b.features.features);
      if (b.surface != null && b.surface.rules != null)
        for (SurfaceRule u : b.surface.rules) resolveList(id, local, u.biomes);
    }
    for (SurfaceRule u : d.worldGen.surface.rules) resolveList(id, local, u.biomes);
    for (StructureDef s : d.worldGen.structures.custom) {
      s.id = resolve(id, s.id);
      resolveList(id, local, s.biomes);
    }
    return d;
  }

  private static void resolveFeatureBiomes(DimensionId id, Set<String> local, List<FeatureDef> fs) {
    for (FeatureDef f : fs) if (f.biomes != null) resolveList(id, local, f.biomes);
  }

  private static void resolveList(DimensionId id, Set<String> local, List<String> ids) {
    if (ids == null) return;
    for (int i = 0; i < ids.size(); i++) {
      String v = ids.get(i);
      if (v.indexOf(':') < 0 && local.contains(v)) ids.set(i, resolve(id, v));
    }
  }

  /**
   * Relative id {@code plains} of dimension {@code mymod:crystal} becomes {@code
   * mymod:crystal/plains}.
   */
  static String resolve(DimensionId dim, String rel) {
    if (rel.indexOf(':') >= 0) return rel;
    return dim.namespace() + ":" + dim.path() + "/" + rel;
  }
}
