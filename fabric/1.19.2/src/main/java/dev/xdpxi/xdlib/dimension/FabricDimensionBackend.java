package dev.xdpxi.xdlib.dimension;

import static dev.xdpxi.xdlib.Common.log;

import com.google.common.collect.ImmutableList;
import com.mojang.serialization.Lifecycle;
import dev.xdpxi.xdlib.api.v7.dimension.Dimension;
import dev.xdpxi.xdlib.api.v7.dimension.DimensionId;
import dev.xdpxi.xdlib.api.v7.dimension.WeatherSettings;
import dev.xdpxi.xdlib.api.v7.dimension.gen.NativeWorld;
import dev.xdpxi.xdlib.api.v7.dimension.platform.ApplyReport;
import dev.xdpxi.xdlib.api.v7.dimension.platform.Capabilities;
import dev.xdpxi.xdlib.api.v7.dimension.platform.Capabilities.Feature;
import dev.xdpxi.xdlib.api.v7.dimension.platform.DimensionBackend;
import dev.xdpxi.xdlib.api.v7.dimension.platform.DimensionState;
import dev.xdpxi.xdlib.api.v7.dimension.platform.DimensionTracker;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;
import net.fabricmc.fabric.api.dimension.v1.FabricDimensions;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.WorldGenerationProgressListener;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.tag.TagKey;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.intprovider.UniformIntProvider;
import net.minecraft.util.registry.DynamicRegistryManager;
import net.minecraft.util.registry.Registry;
import net.minecraft.util.registry.RegistryEntry;
import net.minecraft.util.registry.RegistryKey;
import net.minecraft.util.registry.SimpleRegistry;
import net.minecraft.world.ForcedChunkState;
import net.minecraft.world.Heightmap;
import net.minecraft.world.TeleportTarget;
import net.minecraft.world.World;
import net.minecraft.world.border.WorldBorderListener;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.dimension.DimensionOptions;
import net.minecraft.world.dimension.DimensionType;
import net.minecraft.world.level.UnmodifiableLevelProperties;

/**
 * Dimension backend for Fabric 1.19.2.
 *
 * <p>Minecraft 1.19.2 ignores datapack dimensions, so this backend creates real {@link ServerWorld}
 * objects when the server has started, before the first player can join (the main loop has not
 * begun):
 *
 * <ol>
 *   <li>The {@link DimensionType} is added to the server's dimension type registry (unfreeze, add,
 *       freeze, through an access widener). The login and respawn packets name dimension types by
 *       registry key, so clients need the entry. Clients that join later receive it.
 *   <li>A {@link ServerWorld} with a custom chunk generator is built and put into {@code
 *       MinecraftServer.worlds} (access widener). The {@link DimensionOptions} is not added to the
 *       world generation settings, so level.dat never refers to the custom generator and the world
 *       still opens without XDLib.
 *   <li>Region files live in {@code <world>/dimensions/<namespace>/<path>} and are saved by the
 *       normal server save. On the next start the same code creates the world again and the saved
 *       chunks load.
 * </ol>
 */
public final class FabricDimensionBackend implements DimensionBackend {
  private final Path configDir =
      FabricLoader.getInstance().getConfigDir().resolve("xdlib").resolve("dimensions");
  private final Map<DimensionId, Dimension> defs = new LinkedHashMap<>();
  private final Map<DimensionId, ServerWorld> worlds = new LinkedHashMap<>();
  private final DimensionTracker tracker = new DimensionTracker();
  private volatile MinecraftServer server;

  /** Registers the server event listeners. Call once from the mod initializer. */
  public void hook() {
    ServerLifecycleEvents.SERVER_STARTED.register(this::onServerStarted);
    ServerLifecycleEvents.SERVER_STOPPED.register(this::onServerStopped);
  }

  @Override
  public String name() {
    return "fabric-1.19.2";
  }

  @Override
  public Capabilities capabilities() {
    return new Capabilities(
        EnumSet.of(
            Feature.LIVE_CREATION,
            Feature.ALL_NOISE_TYPES,
            Feature.CUSTOM_HEIGHT,
            Feature.COORDINATE_SCALE,
            Feature.SKY_EFFECTS),
        "Live worlds created when the server starts. Custom biomes, vanilla and custom structures,"
            + " per dimension game rules and weather control are not available on 1.19.2.");
  }

  @Override
  public Path dimensionConfigDir() {
    return configDir;
  }

  @Override
  public synchronized ApplyReport apply(Collection<Dimension> all) {
    ApplyReport r = new ApplyReport();
    MinecraftServer s = server;
    for (Dimension d : all) {
      DimensionId id = d.id();
      if (defs.containsKey(id)) continue;
      defs.put(id, d);
      tracker.defined(id);
      for (String w : unsupported(d)) r.warnings.add(id + ": " + w);
      if (s != null) {
        r.messages.add(id + ": server is running, creating the world now.");
        s.execute(() -> create(s, d));
      }
    }
    return r;
  }

  private static List<String> unsupported(Dimension d) {
    List<String> out = new ArrayList<>();
    if (!d.gameRules.isEmpty())
      out.add("per dimension game rules are ignored on Minecraft 1.19.2.");
    if (d.weather.behavior != WeatherSettings.Behavior.VANILLA)
      out.add("weather control is ignored on Minecraft 1.19.2. The overworld weather applies.");
    if (!d.worldGen.structures.custom.isEmpty())
      out.add("custom structures are not placed on Minecraft 1.19.2.");
    if (d.worldGen.structures.vanillaEnabled)
      out.add("vanilla structures are not generated in XDLib dimensions on Minecraft 1.19.2.");
    return out;
  }

  @Override
  public boolean unload(DimensionId id) {
    // A running world cannot be removed safely. It stays until the server stops.
    return false;
  }

  @Override
  public DimensionState state(DimensionId id) {
    return tracker.state(id);
  }

  @Override
  public String stateNote(DimensionId id) {
    return tracker.note(id);
  }

  // ---- lifecycle ----

  private synchronized void onServerStarted(MinecraftServer s) {
    server = s;
    for (Dimension d : defs.values()) create(s, d);
  }

  private synchronized void onServerStopped(MinecraftServer s) {
    worlds.clear();
    server = null;
    for (DimensionId id : defs.keySet()) tracker.defined(id);
  }

  private synchronized void create(MinecraftServer s, Dimension d) {
    DimensionId id = d.id();
    if (worlds.containsKey(id)) return;
    try {
      Identifier rl = new Identifier(id.namespace(), id.path());
      RegistryKey<World> worldKey = RegistryKey.of(Registry.WORLD_KEY, rl);
      if (s.worlds.containsKey(worldKey)) {
        tracker.failed(
            id, "another mod already owns the world id " + rl + ". Choose a different id.", null);
        return;
      }
      DynamicRegistryManager access = s.getRegistryManager();
      RegistryEntry<DimensionType> type = registerType(access, rl, d);
      ServerWorld overworld = s.getOverworld();
      NativeWorld nw = new NativeWorld(d, overworld.getSeed());
      FabricBiomeSource biomes = new FabricBiomeSource(nw, access.get(Registry.BIOME_KEY));
      FabricChunkGenerator gen =
          new FabricChunkGenerator(access.get(Registry.STRUCTURE_SET_KEY), biomes, nw);
      DimensionOptions options = new DimensionOptions(type, gen);
      UnmodifiableLevelProperties props =
          new UnmodifiableLevelProperties(
              s.getSaveProperties(), s.getSaveProperties().getMainWorldProperties());
      ServerWorld world =
          new ServerWorld(
              s,
              net.minecraft.util.Util.getMainWorkerExecutor(),
              s.session,
              props,
              worldKey,
              options,
              new QuietProgress(),
              false,
              overworld.getSeed(),
              ImmutableList.of(),
              false);
      overworld
          .getWorldBorder()
          .addListener(new WorldBorderListener.WorldBorderSyncer(world.getWorldBorder()));
      s.worlds.put(worldKey, world);
      ServerWorldEvents.LOAD.invoker().onWorldLoad(s, world);
      worlds.put(id, world);
      reinstateForcedChunks(world);
      tracker.created(
          id,
          "ServerWorld "
              + rl
              + " added to the server, folder dimensions/"
              + id.namespace()
              + "/"
              + id.path());
      // Prove the generator works before reporting the dimension as loaded.
      int[] sp = nw.findSpawn();
      world.getChunk(sp[0] >> 4, sp[2] >> 4);
      tracker.loaded(
          id,
          "chunk "
              + (sp[0] >> 4)
              + ","
              + (sp[2] >> 4)
              + " generated, spawn "
              + sp[0]
              + " "
              + sp[1]
              + " "
              + sp[2]);
    } catch (Throwable t) {
      tracker.failed(id, t.toString(), t);
    }
  }

  /**
   * Vanilla does this for its own worlds when it prepares them. Forced chunks are saved, tickets
   * are not.
   */
  private static void reinstateForcedChunks(ServerWorld world) {
    ForcedChunkState forced =
        world
            .getPersistentStateManager()
            .get(ForcedChunkState::fromNbt, ForcedChunkState.CHUNKS_KEY);
    if (forced == null) return;
    it.unimi.dsi.fastutil.longs.LongIterator it = forced.getChunks().iterator();
    while (it.hasNext()) world.getChunkManager().setChunkForced(new ChunkPos(it.nextLong()), true);
  }

  /** Adds the dimension type to the server registry, or reuses it when this id exists already. */
  private RegistryEntry<DimensionType> registerType(
      DynamicRegistryManager access, Identifier rl, Dimension d) {
    Registry<DimensionType> reg = access.get(Registry.DIMENSION_TYPE_KEY);
    RegistryKey<DimensionType> key = RegistryKey.of(Registry.DIMENSION_TYPE_KEY, rl);
    Optional<RegistryEntry<DimensionType>> existing = reg.getEntry(key);
    if (existing.isPresent()) return existing.get();
    if (!(reg instanceof SimpleRegistry))
      throw new IllegalStateException("Dimension type registry is not writable: " + reg.getClass());
    SimpleRegistry<DimensionType> mapped = (SimpleRegistry<DimensionType>) reg;
    mapped.frozen = false;
    try {
      return mapped.add(key, toType(d), Lifecycle.stable());
    } finally {
      mapped.freeze();
    }
  }

  static DimensionType toType(Dimension d) {
    dev.xdpxi.xdlib.api.v7.dimension.DimensionType t = d.type;
    Long fixed = d.time.fixedTime;
    String tag = t.infiniburn.startsWith("#") ? t.infiniburn.substring(1) : t.infiniburn;
    return new DimensionType(
        fixed == null ? OptionalLong.empty() : OptionalLong.of(fixed),
        t.hasSkylight,
        t.hasCeiling,
        t.ultrawarm,
        t.natural,
        t.coordinateScale,
        t.bedWorks,
        t.respawnAnchorWorks,
        t.minY,
        t.height,
        t.logicalHeight,
        TagKey.<Block>of(Registry.BLOCK_KEY, new Identifier(tag)),
        new Identifier(t.effects),
        (float) t.ambientLight,
        new DimensionType.MonsterSettings(
            t.piglinSafe,
            t.hasRaids,
            UniformIntProvider.create(0, t.monsterSpawnLightLevel),
            t.monsterSpawnBlockLightLimit));
  }

  // ---- lookup and teleport ----

  /** The live world of a dimension, or null. Works for vanilla ids too. */
  static ServerWorld worldOf(MinecraftServer s, DimensionId id) {
    return s.getWorld(
        RegistryKey.of(Registry.WORLD_KEY, new Identifier(id.namespace(), id.path())));
  }

  @Override
  public boolean teleport(Object entity, DimensionId id, double x, double y, double z) {
    if (!(entity instanceof Entity)) return false;
    Entity e = (Entity) entity;
    MinecraftServer s = e.getServer();
    if (s == null) return false;
    ServerWorld dest = worldOf(s, id);
    if (dest == null) {
      log.warn(
          "[Dimensions] Teleport to {} failed: the dimension is not loaded ({}).", id, state(id));
      return false;
    }
    Runnable run = () -> move(e, dest, x, y, z);
    if (s.isOnThread()) run.run();
    else s.execute(run);
    return true;
  }

  @Override
  public boolean teleportToSpawn(Object entity, DimensionId id) {
    if (!(entity instanceof Entity)) return false;
    Entity e = (Entity) entity;
    MinecraftServer s = e.getServer();
    if (s == null) return false;
    ServerWorld dest = worldOf(s, id);
    if (dest == null) return false;
    Runnable run =
        () -> {
          double[] p = spawnOf(dest, id);
          move(e, dest, p[0], p[1], p[2]);
        };
    if (s.isOnThread()) run.run();
    else s.execute(run);
    return true;
  }

  private double[] spawnOf(ServerWorld world, DimensionId id) {
    int x;
    int y;
    int z;
    if (world.getChunkManager().getChunkGenerator() instanceof FabricChunkGenerator) {
      int[] sp =
          ((FabricChunkGenerator) world.getChunkManager().getChunkGenerator()).world().findSpawn();
      x = sp[0];
      y = sp[1];
      z = sp[2];
      world.getChunk(x >> 4, z >> 4);
    } else {
      BlockPos bp = world.getSpawnPos();
      x = bp.getX();
      z = bp.getZ();
      world.getChunk(x >> 4, z >> 4);
      y = world.getTopY(Heightmap.Type.MOTION_BLOCKING, x, z);
    }
    return new double[] {x + 0.5, y, z + 0.5};
  }

  private static void move(Entity e, ServerWorld dest, double x, double y, double z) {
    dest.getChunk((int) Math.floor(x) >> 4, (int) Math.floor(z) >> 4); // Generate before arriving.
    if (e.world == dest) {
      if (e instanceof ServerPlayerEntity)
        ((ServerPlayerEntity) e).networkHandler.requestTeleport(x, y, z, e.getYaw(), e.getPitch());
      else e.requestTeleport(x, y, z);
      return;
    }
    FabricDimensions.teleport(
        e, dest, new TeleportTarget(new Vec3d(x, y, z), Vec3d.ZERO, e.getYaw(), e.getPitch()));
  }

  /** Chunk progress listener that does nothing. */
  private static final class QuietProgress implements WorldGenerationProgressListener {
    @Override
    public void start(ChunkPos spawnPos) {}

    @Override
    public void setChunkStatus(ChunkPos pos, ChunkStatus status) {}

    @Override
    public void start() {}

    @Override
    public void stop() {}
  }
}
