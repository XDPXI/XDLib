package dev.xdpxi.xdlib.dimension;

import static dev.xdpxi.xdlib.Common.log;

import com.mojang.serialization.Lifecycle;
import dev.xdpxi.xdlib.api.v7.dimension.Dimension;
import dev.xdpxi.xdlib.api.v7.dimension.DimensionId;
import dev.xdpxi.xdlib.api.v7.dimension.gen.NativeWorld;
import dev.xdpxi.xdlib.api.v7.dimension.platform.ApplyReport;
import dev.xdpxi.xdlib.api.v7.dimension.platform.Capabilities;
import dev.xdpxi.xdlib.api.v7.dimension.platform.Capabilities.Feature;
import dev.xdpxi.xdlib.api.v7.dimension.platform.DimensionBackend;
import dev.xdpxi.xdlib.api.v7.dimension.platform.DimensionState;
import dev.xdpxi.xdlib.api.v7.dimension.platform.DimensionTracker;
import java.nio.file.Path;
import java.util.Collection;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.OptionalLong;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.progress.ChunkProgressListener;
import net.minecraft.tags.TagKey;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.border.BorderChangeListener;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.DerivedLevelData;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.fml.loading.FMLPaths;
import org.jetbrains.annotations.Nullable;

/**
 * Dimension backend for Forge 1.19.2.
 *
 * <p>Minecraft 1.19.2 ignores datapack dimensions, so this backend creates real {@link ServerLevel}
 * objects while the server starts:
 *
 * <ol>
 *   <li>{@link ServerStartingEvent}: the overworld exists, no player has joined.
 *   <li>The {@link DimensionType} is added to the server's dimension type registry (Forge's {@code
 *       MappedRegistry.unfreeze()}, then frozen again), because the login and respawn packets name
 *       dimension types by registry key. Clients that join later receive it with the login packet.
 *   <li>A {@link ServerLevel} with a custom {@code ChunkGenerator} is built and put into the
 *       server's level map ({@code forgeGetWorldMap}). The {@link LevelStem} is <em>not</em> added
 *       to the world generation settings, so level.dat never refers to the custom generator and the
 *       world still opens without XDLib.
 *   <li>Region files live in {@code <world>/dimensions/<namespace>/<path>} and are saved by the
 *       normal server save. On the next start the same code creates the level again and the saved
 *       chunks load.
 * </ol>
 */
public final class ForgeDimensionBackend implements DimensionBackend {
  private final Path configDir = FMLPaths.CONFIGDIR.get().resolve("xdlib").resolve("dimensions");
  private final Map<DimensionId, Dimension> defs = new LinkedHashMap<>();
  private final Map<DimensionId, ServerLevel> levels = new LinkedHashMap<>();
  private final DimensionTracker tracker = new DimensionTracker();
  private volatile MinecraftServer server;

  /** Registers the server event listeners. Call once from the mod constructor. */
  public void hook() {
    MinecraftForge.EVENT_BUS.addListener(this::onServerStarting);
    MinecraftForge.EVENT_BUS.addListener(this::onServerStopped);
  }

  @Override
  public String name() {
    return "forge-1.19.2";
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
        "Live levels created at server start. Custom biomes, vanilla and custom structures,"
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
        r.messages.add(id + ": server is running, creating the level now.");
        s.execute(() -> create(s, d));
      }
    }
    return r;
  }

  private static java.util.List<String> unsupported(Dimension d) {
    java.util.List<String> out = new java.util.ArrayList<>();
    if (!d.gameRules.isEmpty())
      out.add("per dimension game rules are ignored on Minecraft 1.19.2.");
    if (d.weather.behavior != dev.xdpxi.xdlib.api.v7.dimension.WeatherSettings.Behavior.VANILLA)
      out.add("weather control is ignored on Minecraft 1.19.2. The overworld weather applies.");
    if (!d.worldGen.structures.custom.isEmpty())
      out.add("custom structures are not placed on Minecraft 1.19.2.");
    if (d.worldGen.structures.vanillaEnabled)
      out.add("vanilla structures are not generated in XDLib dimensions on Minecraft 1.19.2.");
    return out;
  }

  @Override
  public synchronized boolean unload(DimensionId id) {
    // A running level cannot be removed safely. It stays until the server stops.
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

  private synchronized void onServerStarting(ServerStartingEvent e) {
    server = e.getServer();
    for (Dimension d : defs.values()) create(server, d);
  }

  private synchronized void onServerStopped(ServerStoppedEvent e) {
    levels.clear();
    server = null;
    for (DimensionId id : defs.keySet()) tracker.defined(id);
  }

  private synchronized void create(MinecraftServer s, Dimension d) {
    DimensionId id = d.id();
    if (levels.containsKey(id)) return;
    try {
      ResourceLocation rl = new ResourceLocation(id.namespace(), id.path());
      ResourceKey<Level> levelKey = ResourceKey.create(Registry.DIMENSION_REGISTRY, rl);
      if (s.forgeGetWorldMap().containsKey(levelKey)) {
        tracker.failed(
            id, "another mod already owns the level id " + rl + ". Choose a different id.", null);
        return;
      }
      RegistryAccess access = s.registryAccess();
      Holder<DimensionType> type = registerType(access, rl, d);
      ServerLevel overworld = s.overworld();
      NativeWorld nw = new NativeWorld(d, overworld.getSeed());
      XdBiomeSource biomes = new XdBiomeSource(nw, access.registryOrThrow(Registry.BIOME_REGISTRY));
      XdChunkGenerator gen =
          new XdChunkGenerator(access.registryOrThrow(Registry.STRUCTURE_SET_REGISTRY), biomes, nw);
      LevelStem stem = new LevelStem(type, gen);
      DerivedLevelData data =
          new DerivedLevelData(s.getWorldData(), s.getWorldData().overworldData());
      ServerLevel level =
          new ServerLevel(
              s,
              Util.backgroundExecutor(),
              s.storageSource,
              data,
              levelKey,
              stem,
              new QuietProgress(),
              false,
              overworld.getSeed(),
              com.google.common.collect.ImmutableList.of(),
              false);
      overworld
          .getWorldBorder()
          .addListener(
              new BorderChangeListener.DelegateBorderChangeListener(level.getWorldBorder()));
      s.forgeGetWorldMap().put(levelKey, level);
      s.markWorldsDirty();
      MinecraftForge.EVENT_BUS.post(new LevelEvent.Load(level));
      levels.put(id, level);
      reinstateForcedChunks(level);
      tracker.created(
          id,
          "ServerLevel "
              + rl
              + " added to the server, folder dimensions/"
              + id.namespace()
              + "/"
              + id.path());
      // Prove the generator works before reporting the dimension as loaded.
      int[] sp = nw.findSpawn();
      level.getChunk(sp[0] >> 4, sp[2] >> 4);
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
   * Vanilla does this for its own levels in prepareLevels. Forced chunks are saved, tickets are
   * not.
   */
  private static void reinstateForcedChunks(ServerLevel level) {
    net.minecraft.world.level.ForcedChunksSavedData forced =
        level.getDataStorage().get(net.minecraft.world.level.ForcedChunksSavedData::load, "chunks");
    if (forced == null) return;
    it.unimi.dsi.fastutil.longs.LongIterator it = forced.getChunks().iterator();
    while (it.hasNext())
      level.getChunkSource().updateChunkForced(new ChunkPos(it.nextLong()), true);
    net.minecraftforge.common.world.ForgeChunkManager.reinstatePersistentChunks(level, forced);
  }

  /** Adds the dimension type to the server registry, or reuses it when this id exists already. */
  private Holder<DimensionType> registerType(
      RegistryAccess access, ResourceLocation rl, Dimension d) {
    Registry<DimensionType> reg = access.registryOrThrow(Registry.DIMENSION_TYPE_REGISTRY);
    ResourceKey<DimensionType> key = ResourceKey.create(Registry.DIMENSION_TYPE_REGISTRY, rl);
    java.util.Optional<Holder<DimensionType>> existing = reg.getHolder(key);
    if (existing.isPresent()) return existing.get();
    if (!(reg instanceof MappedRegistry))
      throw new IllegalStateException("Dimension type registry is not writable: " + reg.getClass());
    MappedRegistry<DimensionType> mapped = (MappedRegistry<DimensionType>) reg;
    mapped.unfreeze();
    try {
      return mapped.register(key, toType(d), Lifecycle.stable());
    } finally {
      mapped.freeze();
    }
  }

  static DimensionType toType(Dimension d) {
    dev.xdpxi.xdlib.api.v7.dimension.DimensionType t = d.type;
    Long fixed = d.time.fixedTime;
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
        TagKey.<Block>create(
            Registry.BLOCK_REGISTRY,
            new ResourceLocation(
                t.infiniburn.startsWith("#") ? t.infiniburn.substring(1) : t.infiniburn)),
        new ResourceLocation(t.effects),
        (float) t.ambientLight,
        new DimensionType.MonsterSettings(
            t.piglinSafe,
            t.hasRaids,
            UniformInt.of(0, t.monsterSpawnLightLevel),
            t.monsterSpawnBlockLightLimit));
  }

  // ---- lookup and teleport ----

  /** The live level of a dimension, or null. Works for vanilla ids too. */
  @Nullable
  static ServerLevel levelOf(MinecraftServer s, DimensionId id) {
    return s.getLevel(
        ResourceKey.create(
            Registry.DIMENSION_REGISTRY, new ResourceLocation(id.namespace(), id.path())));
  }

  /** The live backend, or null when the running backend is another one. */
  static ForgeDimensionBackend current() {
    DimensionBackend b = dev.xdpxi.xdlib.api.v7.dimension.Dimensions.backend();
    return b instanceof ForgeDimensionBackend ? (ForgeDimensionBackend) b : null;
  }

  @Override
  public boolean teleport(Object entity, DimensionId id, double x, double y, double z) {
    if (!(entity instanceof Entity)) return false;
    Entity e = (Entity) entity;
    MinecraftServer s = e.getServer();
    if (s == null) return false;
    ServerLevel dest = levelOf(s, id);
    if (dest == null) {
      log.warn(
          "[Dimensions] Teleport to {} failed: the dimension is not loaded ({}).", id, state(id));
      return false;
    }
    Runnable run = () -> move(e, dest, x, y, z);
    if (s.isSameThread()) run.run();
    else s.execute(run);
    return true;
  }

  @Override
  public boolean teleportToSpawn(Object entity, DimensionId id) {
    if (!(entity instanceof Entity)) return false;
    Entity e = (Entity) entity;
    MinecraftServer s = e.getServer();
    if (s == null) return false;
    ServerLevel dest = levelOf(s, id);
    if (dest == null) return false;
    Runnable run =
        () -> {
          double[] p = spawnOf(dest, id);
          move(e, dest, p[0], p[1], p[2]);
        };
    if (s.isSameThread()) run.run();
    else s.execute(run);
    return true;
  }

  private double[] spawnOf(ServerLevel level, DimensionId id) {
    ServerLevel own;
    synchronized (this) {
      own = levels.get(id);
    }
    int x;
    int y;
    int z;
    if (own != null && level.getChunkSource().getGenerator() instanceof XdChunkGenerator) {
      int[] sp = ((XdChunkGenerator) level.getChunkSource().getGenerator()).world().findSpawn();
      x = sp[0];
      y = sp[1];
      z = sp[2];
      level.getChunk(x >> 4, z >> 4);
    } else {
      BlockPos bp = level.getSharedSpawnPos();
      x = bp.getX();
      z = bp.getZ();
      level.getChunk(x >> 4, z >> 4);
      y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
    }
    return new double[] {x + 0.5, y, z + 0.5};
  }

  private static void move(Entity e, ServerLevel dest, double x, double y, double z) {
    dest.getChunk((int) Math.floor(x) >> 4, (int) Math.floor(z) >> 4); // Generate before arriving.
    if (e instanceof ServerPlayer) {
      ((ServerPlayer) e).teleportTo(dest, x, y, z, e.getYRot(), e.getXRot());
    } else if (e.level == dest) {
      e.teleportTo(x, y, z);
    } else {
      e.changeDimension(
          dest,
          new net.minecraftforge.common.util.ITeleporter() {
            @Override
            public net.minecraft.world.level.portal.PortalInfo getPortalInfo(
                Entity entity,
                ServerLevel destWorld,
                java.util.function.Function<
                        ServerLevel, net.minecraft.world.level.portal.PortalInfo>
                    defaultPortalInfo) {
              return new net.minecraft.world.level.portal.PortalInfo(
                  new net.minecraft.world.phys.Vec3(x, y, z),
                  net.minecraft.world.phys.Vec3.ZERO,
                  entity.getYRot(),
                  entity.getXRot());
            }
          });
    }
  }

  /** Chunk progress listener that does nothing. */
  private static final class QuietProgress implements ChunkProgressListener {
    @Override
    public void updateSpawnPos(ChunkPos pos) {}

    @Override
    public void onStatusChange(ChunkPos pos, @Nullable ChunkStatus status) {}

    @Override
    public void start() {}

    @Override
    public void stop() {}
  }
}
