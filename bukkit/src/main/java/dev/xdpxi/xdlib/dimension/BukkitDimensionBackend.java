package dev.xdpxi.xdlib.dimension;

import static dev.xdpxi.xdlib.Common.log;

import dev.xdpxi.xdlib.api.v7.dimension.Dimension;
import dev.xdpxi.xdlib.api.v7.dimension.DimensionId;
import dev.xdpxi.xdlib.api.v7.dimension.platform.ApplyReport;
import dev.xdpxi.xdlib.api.v7.dimension.platform.Capabilities;
import dev.xdpxi.xdlib.api.v7.dimension.platform.Capabilities.Feature;
import dev.xdpxi.xdlib.api.v7.dimension.platform.DimensionBackend;
import dev.xdpxi.xdlib.api.v7.dimension.worldgen.*;
import dev.xdpxi.xdlib.api.v7.util.Json;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.server.ServerLoadEvent;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

/**
 * Bukkit, Spigot and Paper backend. Each dimension becomes a live world that uses a custom chunk
 * generator, so a dimension exists right after registration, without a restart.
 *
 * <p>Limits of this platform, also in {@code docs/dimensions/README.md}: the build height follows
 * the world environment (Overworld -64 to 320, Nether and End 0 to 256), biomes are shown as their
 * {@code visualBiome}, sky effects and coordinate scale are not available, and vanilla structures
 * are all or nothing.
 */
public final class BukkitDimensionBackend implements DimensionBackend, Listener {
  static final String MARKER = "xdlib_dimension.json";

  private final JavaPlugin plugin;
  private final BlockCache blocks = new BlockCache();

  /** World folder name to the effective dimension. */
  private final Map<String, Dimension> byWorld = new ConcurrentHashMap<>();

  private final Map<String, BukkitTask> tasks = new ConcurrentHashMap<>();
  private volatile boolean ready;
  private final DimensionListener listener;

  public BukkitDimensionBackend(JavaPlugin plugin) {
    this.plugin = plugin;
    this.listener = new DimensionListener(this);
    // Worlds cannot be created before the server finished loading its own.
    this.ready = !Bukkit.getWorlds().isEmpty();
    Bukkit.getPluginManager().registerEvents(this, plugin);
    Bukkit.getPluginManager().registerEvents(listener, plugin);
  }

  @Override
  public String name() {
    return "bukkit";
  }

  @Override
  public Capabilities capabilities() {
    return new Capabilities(
        EnumSet.of(
            Feature.LIVE_CREATION,
            Feature.ALL_NOISE_TYPES,
            Feature.CUSTOM_STRUCTURES,
            Feature.DIMENSION_GAME_RULES,
            Feature.TIME_AND_WEATHER_CONTROL,
            Feature.MULTITHREADED_GENERATION,
            Feature.UNLOAD),
        "Native chunk generator on " + Bukkit.getName() + " " + Bukkit.getBukkitVersion());
  }

  @Override
  public Path dimensionConfigDir() {
    return plugin.getDataFolder().toPath().resolve("dimensions");
  }

  Dimension dimensionOf(World world) {
    return byWorld.get(world.getName());
  }

  @EventHandler
  public void onServerLoad(ServerLoadEvent event) {
    if (event.getType() != ServerLoadEvent.LoadType.STARTUP) return;
    ready = true;
    apply(dev.xdpxi.xdlib.api.v7.dimension.Dimensions.all());
  }

  @Override
  public ApplyReport apply(Collection<Dimension> all) {
    ApplyReport report = new ApplyReport();
    for (Dimension d : all) byWorld.put(d.id().fileSafe(), effective(d, null));
    if (!ready) {
      report.messages.add("Server is still loading. Worlds are created when it is done.");
      return report;
    }
    if (!Bukkit.isPrimaryThread()) {
      List<Dimension> copy = new ArrayList<>(all);
      Bukkit.getScheduler().runTask(plugin, () -> create(copy, new ApplyReport(), true));
      report.messages.add("Creating worlds on the main thread.");
      return report;
    }
    create(all, report, false);
    return report;
  }

  private void create(Collection<Dimension> all, ApplyReport report, boolean logIt) {
    for (Dimension d : all) {
      try {
        createWorld(d, report);
      } catch (RuntimeException e) {
        report.errors.add(d.id() + ": " + e);
      }
    }
    if (logIt) {
      for (String m : report.messages) log.info("[Dimensions] {}", m);
      for (String w : report.warnings) log.warn("[Dimensions] {}", w);
      for (String e : report.errors) log.error("[Dimensions] {}", e);
    }
  }

  /** The dimension as this platform can build it: height follows the world environment. */
  private Dimension effective(Dimension d, ApplyReport report) {
    Dimension e = d.copy();
    World.Environment env = environment(d);
    int min = env == World.Environment.NORMAL ? -64 : 0;
    int height = env == World.Environment.NORMAL ? 384 : 256;
    if (report != null && (d.type.minY != min || d.type.height != height))
      report.warnings.add(
          d.id()
              + ": build height "
              + d.type.minY
              + ".."
              + (d.type.minY + d.type.height)
              + " is not available on Bukkit. Using "
              + min
              + ".."
              + (min + height)
              + " from the "
              + env
              + " environment.");
    e.type.minY = min;
    e.type.height = height;
    e.type.logicalHeight = Math.min(e.type.logicalHeight, height);
    return e;
  }

  private static World.Environment environment(Dimension d) {
    switch (d.type.base) {
      case NETHER:
        return World.Environment.NETHER;
      case END:
        return World.Environment.THE_END;
      default:
        return World.Environment.NORMAL;
    }
  }

  private void createWorld(Dimension original, ApplyReport report) {
    DimensionId id = original.id();
    String name = id.fileSafe();
    Dimension d = effective(original, report);
    warnUnsupported(d, report);
    byWorld.put(name, d);
    World existing = Bukkit.getWorld(name);
    if (existing != null) {
      configure(existing, d, false);
      return;
    }
    File folder = new File(Bukkit.getWorldContainer(), name);
    boolean freshFolder = !folder.exists();
    Long markedSeed = null;
    if (!freshFolder) {
      File marker = new File(folder, MARKER);
      if (!marker.isFile()) {
        String[] content = folder.list();
        if (content != null && content.length > 0) {
          report.errors.add(
              id
                  + ": world folder '"
                  + name
                  + "' exists and was not created by XDLib. Not touching it. Rename or remove it.");
          return;
        }
      } else {
        try {
          Map<String, Object> m =
              Json.parseObject(
                  new String(Files.readAllBytes(marker.toPath()), StandardCharsets.UTF_8));
          if (!id.toString().equals(m.get("id"))) {
            report.errors.add(
                id + ": world folder '" + name + "' belongs to dimension " + m.get("id"));
            return;
          }
          Object s = m.get("seed");
          if (s instanceof Number) markedSeed = ((Number) s).longValue();
        } catch (IOException | RuntimeException e) {
          report.errors.add(id + ": cannot read " + MARKER + ": " + e.getMessage());
          return;
        }
      }
    }
    List<String> missing = unknownBlocks(d);
    if (!missing.isEmpty()) {
      report.errors.add(id + ": this server does not know these blocks: " + missing);
      return;
    }

    SamplerHolder holder = new SamplerHolder(d);
    List<BlockPopulator> populators = new ArrayList<>();
    populators.add(new DimensionPopulator(holder, blocks));
    WorldCreator wc = new WorldCreator(name);
    wc.environment(environment(d));
    wc.generator(new DimensionChunkGenerator(holder, blocks, populators));
    wc.biomeProvider(new DimensionBiomeProvider(holder));
    wc.generateStructures(d.worldGen.structures.vanillaEnabled);
    Long seed = d.worldGen.seed != null ? d.worldGen.seed : markedSeed;
    if (seed != null) wc.seed(seed);
    World world = Bukkit.createWorld(wc);
    if (world == null) {
      report.errors.add(id + ": the server could not create world '" + name + "'");
      return;
    }
    writeMarker(world, id, d);
    configure(world, d, freshFolder);
    report.messages.add("Created world '" + name + "' for " + id);
  }

  private void warnUnsupported(Dimension d, ApplyReport report) {
    String p = d.id() + ": ";
    if (d.type.coordinateScale != 1.0 && d.type.coordinateScale != 8.0)
      report.warnings.add(
          p + "coordinateScale is ignored on Bukkit (portals use the server rules).");
    if (!"minecraft:overworld".equals(d.type.effects) || d.type.ambientLight > 0)
      report.warnings.add(
          p + "sky effects and ambient light need a client side mod and are ignored.");
    if (d.sky.skyColor != null || d.sky.fogColor != null)
      report.warnings.add(p + "sky and fog colors are ignored on Bukkit.");
    if (d.worldGen.structures.vanillaEnabled && !d.worldGen.structures.vanilla.isEmpty())
      report.warnings.add(
          p + "vanilla structures are all or nothing on Bukkit. The individual list is ignored.");
    for (FeatureDef f : d.worldGen.features.features)
      if (f.kind == FeatureKind.VANILLA || f.kind == FeatureKind.CUSTOM)
        report.warnings.add(
            p + "feature '" + f.name + "' of kind " + f.kind + " needs a datapack backend.");
    for (BiomeDef b : d.worldGen.biomes.biomes) {
      if (!DimensionBiomeProvider.exists(b.visualBiome))
        report.warnings.add(
            p + "biome " + b.id + ": unknown visualBiome " + b.visualBiome + ", using plains.");
      if (!b.spawns.isEmpty())
        report.warnings.add(
            p
                + "biome "
                + b.id
                + ": custom spawns are ignored, the visual biome's spawns are used.");
    }
  }

  /** Every block id the dimension can place that this server cannot parse. */
  private List<String> unknownBlocks(Dimension d) {
    List<String> all = new ArrayList<>();
    WorldGen g = d.worldGen;
    collect(all, g.surface);
    for (BiomeDef b : g.biomes.biomes) {
      if (b.surface != null) collect(all, b.surface);
      if (b.features != null) collectFeatures(all, b.features.features);
    }
    all.add(g.fluids.seaFluid);
    all.add(g.fluids.deepFluid);
    collectFeatures(all, g.features.features);
    List<String> bad = new ArrayList<>();
    for (String s : all) if (s != null && !blocks.isValid(s) && !bad.contains(s)) bad.add(s);
    return bad;
  }

  private static void collect(List<String> out, SurfaceConfig s) {
    out.add(s.stoneBlock);
    out.add(s.deepBlock);
    out.add(s.topBlock);
    out.add(s.fillerBlock);
    out.add(s.underwaterBlock);
    for (SurfaceRule r : s.rules) out.add(r.block);
  }

  private static void collectFeatures(List<String> out, List<FeatureDef> fs) {
    for (FeatureDef f : fs) {
      switch (f.kind) {
        case TREE:
          out.add(f.trunkBlock);
          out.add(f.leavesBlock);
          break;
        case ORE:
          out.add(f.block);
          out.add(f.deepBlock);
          out.addAll(f.replaces);
          break;
        case PATCH:
        case LAKE:
        case SPRING:
          out.add(f.block);
          break;
        default:
          break;
      }
    }
  }

  private void writeMarker(World world, DimensionId id, Dimension d) {
    Map<String, Object> m = new LinkedHashMap<>();
    m.put("generator", "XDLib dimensions");
    m.put("id", id.toString());
    m.put("seed", world.getSeed());
    m.put("minY", world.getMinHeight());
    m.put("height", world.getMaxHeight() - world.getMinHeight());
    try {
      Files.write(
          new File(world.getWorldFolder(), MARKER).toPath(),
          Json.write(m).getBytes(StandardCharsets.UTF_8));
    } catch (IOException e) {
      log.warn("[Dimensions] Cannot write marker for {}: {}", id, e.getMessage());
    }
  }

  /** Applies game rules, time and weather to a live world. */
  private void configure(World world, Dimension d, boolean firstCreation) {
    for (Map.Entry<String, String> e : d.gameRules.entrySet()) {
      Object rule = Rules.find(e.getKey());
      if (rule == null) {
        log.warn("[Dimensions] {}: unknown game rule '{}'", d.id(), e.getKey());
        continue;
      }
      Rules.set(world, rule, e.getValue());
    }
    if (firstCreation && d.time.startTime != null) world.setTime(d.time.startTime);
    boolean fixed = d.time.fixedTime != null;
    Object daylight = daylightRule();
    if (daylight != null && (fixed || !d.time.daylightCycle)) Rules.set(world, daylight, "false");
    else if (daylight != null && !d.gameRules.containsKey(Rules.name(daylight)))
      Rules.set(world, daylight, "true");
    if (fixed) world.setTime(d.time.fixedTime);
    switch (d.weather.behavior) {
      case CLEAR:
        world.setStorm(false);
        world.setThundering(false);
        break;
      case RAIN:
        world.setStorm(true);
        world.setThundering(false);
        break;
      case STORM:
        world.setStorm(true);
        world.setThundering(true);
        break;
      default:
        break;
    }
    startTasks(world, d);
  }

  /** The day cycle rule. Its name changed between Minecraft versions, so look it up by name. */
  private static Object daylightRule() {
    for (String n : new String[] {"advance_time", "doDaylightCycle"}) {
      Object r = Rules.find(n);
      if (r != null) return r;
    }
    return null;
  }

  /**
   * Game rule access by reflection. {@code GameRule} is a class in Spigot and an interface in Paper
   * 1.21.11, so code compiled against one fails on the other with IncompatibleClassChangeError.
   */
  private static final class Rules {
    private static final Class<?> RULE;
    private static final java.lang.reflect.Method GET_BY_NAME;
    private static final java.lang.reflect.Method GET_NAME;
    private static final java.lang.reflect.Method GET_TYPE;
    private static final java.lang.reflect.Method SET;

    static {
      Class<?> c = null;
      java.lang.reflect.Method byName = null;
      java.lang.reflect.Method name = null;
      java.lang.reflect.Method type = null;
      java.lang.reflect.Method set = null;
      try {
        c = Class.forName("org.bukkit.GameRule");
        byName = c.getMethod("getByName", String.class);
        name = c.getMethod("getName");
        type = c.getMethod("getType");
        set = World.class.getMethod("setGameRule", c, Object.class);
      } catch (ReflectiveOperationException | RuntimeException e) {
        log.warn("[Dimensions] Game rules are not available on this server: {}", e.toString());
      }
      RULE = c;
      GET_BY_NAME = byName;
      GET_NAME = name;
      GET_TYPE = type;
      SET = set;
    }

    /**
     * Finds a rule by name. Minecraft 1.21.11 renamed rules from camelCase to snake_case, so the
     * camelCase name is also tried as snake_case, with and without a leading "do".
     */
    static Object find(String ruleName) {
      if (GET_BY_NAME == null) return null;
      String snake =
          ruleName.replaceAll("([a-z0-9])([A-Z])", "$1_$2").toLowerCase(java.util.Locale.ROOT);
      String[] candidates =
          snake.startsWith("do_")
              ? new String[] {ruleName, snake, snake.substring(3)}
              : new String[] {ruleName, snake};
      for (String c : candidates) {
        try {
          Object r = GET_BY_NAME.invoke(null, c);
          if (r != null) return r;
        } catch (ReflectiveOperationException | RuntimeException e) {
          // Try the next spelling.
        }
      }
      return null;
    }

    static String name(Object rule) {
      try {
        return (String) GET_NAME.invoke(rule);
      } catch (ReflectiveOperationException | RuntimeException e) {
        return String.valueOf(rule);
      }
    }

    static void set(World w, Object rule, String value) {
      if (rule == null || SET == null || RULE == null) return;
      try {
        Object v;
        if (GET_TYPE.invoke(rule) == Boolean.class) v = Boolean.parseBoolean(value);
        else v = Integer.parseInt(value);
        SET.invoke(w, rule, v);
      } catch (ReflectiveOperationException | RuntimeException e) {
        log.warn(
            "[Dimensions] Cannot set game rule {} to '{}': {}", name(rule), value, e.toString());
      }
    }
  }

  private void startTasks(World world, Dimension d) {
    String key = world.getName();
    BukkitTask old = tasks.remove(key);
    if (old != null) old.cancel();
    boolean speed = d.time.timeSpeed != 1.0 && d.time.fixedTime == null && d.time.daylightCycle;
    boolean fixed = d.time.fixedTime != null;
    boolean weather =
        d.weather.behavior == dev.xdpxi.xdlib.api.v7.dimension.WeatherSettings.Behavior.RAIN
            || d.weather.behavior
                == dev.xdpxi.xdlib.api.v7.dimension.WeatherSettings.Behavior.STORM;
    if (!speed && !fixed && !weather) return;
    try {
      final double[] acc = {0};
      BukkitTask t =
          Bukkit.getScheduler()
              .runTaskTimer(
                  plugin,
                  () -> {
                    if (speed) {
                      acc[0] += d.time.timeSpeed - 1.0;
                      long whole = (long) acc[0];
                      if (whole != 0) {
                        acc[0] -= whole;
                        world.setFullTime(world.getFullTime() + whole);
                      }
                    }
                    if (fixed
                        && world.getTime() != d.time.fixedTime
                        && world.getFullTime() % 20 == 0) world.setTime(d.time.fixedTime);
                    if (weather && world.getFullTime() % 100 == 0) {
                      world.setStorm(true);
                      world.setThundering(
                          d.weather.behavior
                              == dev.xdpxi.xdlib.api.v7.dimension.WeatherSettings.Behavior.STORM);
                    }
                  },
                  1L,
                  1L);
      tasks.put(key, t);
    } catch (UnsupportedOperationException e) {
      log.warn(
          "[Dimensions] {}: time speed, fixed time and forced weather need the Bukkit scheduler, which this server (Folia) does not offer.",
          d.id());
    }
  }

  @Override
  public boolean unload(DimensionId id) {
    String name = id.fileSafe();
    BukkitTask t = tasks.remove(name);
    if (t != null) t.cancel();
    World w = Bukkit.getWorld(name);
    byWorld.remove(name);
    if (w == null) return false;
    World fallback = Bukkit.getWorlds().get(0);
    for (Player p : new ArrayList<>(w.getPlayers())) p.teleport(fallback.getSpawnLocation());
    return Bukkit.unloadWorld(w, true);
  }

  /** Stops tasks. Called when the plugin is disabled. World data is saved by the server. */
  public void shutdown() {
    for (BukkitTask t : tasks.values()) t.cancel();
    tasks.clear();
    byWorld.clear();
  }
}
