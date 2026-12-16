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
import java.util.OptionalLong;
import java.util.function.Function;
import net.minecraft.block.PortalInfo;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.RegistryKey;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Util;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.registry.DynamicRegistries;
import net.minecraft.util.registry.MutableRegistry;
import net.minecraft.util.registry.Registry;
import net.minecraft.world.DimensionType;
import net.minecraft.world.ForcedChunksSaveData;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.border.IBorderListener;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.chunk.listener.IChunkStatusListener;
import net.minecraft.world.gen.Heightmap;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.world.storage.DerivedWorldInfo;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.ITeleporter;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.event.server.FMLServerStartedEvent;
import net.minecraftforge.fml.event.server.FMLServerStoppedEvent;
import net.minecraftforge.fml.loading.FMLPaths;

/**
 * Dimension backend for Forge 1.16.5.
 *
 * <p>Minecraft 1.16.5 reads dimensions from {@code level.dat} only, so this backend builds real
 * {@link ServerWorld} objects after the server has loaded its worlds and before its main loop
 * starts (no player can join earlier):
 *
 * <ol>
 *   <li>The {@link DimensionType} is added to the server's dimension type registry. 1.16.5
 *       registries have no freeze, so no unsafe step is needed.
 *   <li>A {@link ServerWorld} with a custom {@code ChunkGenerator} is created and put into the
 *       server's world map ({@code forgeGetWorldMap}). The {@code Dimension} entry is not added to
 *       the world generation settings, so level.dat never refers to the custom generator.
 *   <li>Region files live in {@code <world>/dimensions/<namespace>/<path>} and are saved by the
 *       normal server save. The next start creates the world again and its saved chunks load.
 * </ol>
 *
 * <p>Limits of 1.16.5: build height is 0 to 255 (a taller definition is cut and a warning is
 * logged), and a dimension type has no min Y.
 */
public final class ForgeDimensionBackend implements DimensionBackend {
  private final Path configDir = FMLPaths.CONFIGDIR.get().resolve("xdlib").resolve("dimensions");
  private final Map<DimensionId, Dimension> defs = new LinkedHashMap<DimensionId, Dimension>();
  private final Map<DimensionId, ServerWorld> worlds = new LinkedHashMap<DimensionId, ServerWorld>();
  private final DimensionTracker tracker = new DimensionTracker();
  private volatile MinecraftServer server;

  /** Registers the server event listeners. Call once from the mod constructor. */
  public void hook() {
    MinecraftForge.EVENT_BUS.addListener(this::onServerStarted);
    MinecraftForge.EVENT_BUS.addListener(this::onServerStopped);
  }

  @Override
  public String name() {
    return "forge-1.16.5";
  }

  @Override
  public Capabilities capabilities() {
    return new Capabilities(
        EnumSet.of(
            Feature.LIVE_CREATION, Feature.ALL_NOISE_TYPES, Feature.COORDINATE_SCALE, Feature.SKY_EFFECTS),
        "Live worlds created when the server starts. Height is 0 to 255. Custom biomes, structures,"
            + " per dimension game rules and weather control are not available on 1.16.5.");
  }

  @Override
  public Path dimensionConfigDir() {
    return configDir;
  }

  @Override
  public synchronized ApplyReport apply(Collection<Dimension> all) {
    ApplyReport r = new ApplyReport();
    final MinecraftServer s = server;
    for (final Dimension d : all) {
      DimensionId id = d.id();
      if (defs.containsKey(id)) continue;
      defs.put(id, d);
      tracker.defined(id);
      for (String w : unsupported(d)) r.warnings.add(id + ": " + w);
      if (s != null) {
        r.messages.add(id + ": server is running, creating the world now.");
        s.execute(
            new Runnable() {
              @Override
              public void run() {
                create(s, d);
              }
            });
      }
    }
    return r;
  }

  private static List<String> unsupported(Dimension d) {
    List<String> out = new ArrayList<String>();
    if (d.type.minY != 0 || d.type.height != 256)
      out.add("Minecraft 1.16.5 builds from y 0 to 255. The height range is cut to that.");
    if (!d.gameRules.isEmpty()) out.add("per dimension game rules are ignored on Minecraft 1.16.5.");
    if (d.weather.behavior != WeatherSettings.Behavior.VANILLA)
      out.add("weather control is ignored on Minecraft 1.16.5. The overworld weather applies.");
    if (!d.worldGen.structures.custom.isEmpty())
      out.add("custom structures are not placed on Minecraft 1.16.5.");
    if (d.worldGen.structures.vanillaEnabled)
      out.add("vanilla structures are not generated in XDLib dimensions on Minecraft 1.16.5.");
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

  private synchronized void onServerStarted(FMLServerStartedEvent e) {
    server = e.getServer();
    for (Dimension d : defs.values()) create(server, d);
  }

  private synchronized void onServerStopped(FMLServerStoppedEvent e) {
    worlds.clear();
    server = null;
    for (DimensionId id : defs.keySet()) tracker.defined(id);
  }

  private synchronized void create(MinecraftServer s, Dimension requested) {
    DimensionId id = requested.id();
    if (worlds.containsKey(id)) return;
    try {
      Dimension d = NativeWorld.withHeightLimit(requested, 0, 256);
      ResourceLocation rl = new ResourceLocation(id.namespace(), id.path());
      RegistryKey<World> worldKey = RegistryKey.create(Registry.DIMENSION_REGISTRY, rl);
      if (s.forgeGetWorldMap().containsKey(worldKey)) {
        tracker.failed(id, "another mod already owns the world id " + rl + ". Choose a different id.", null);
        return;
      }
      DynamicRegistries access = s.registryAccess();
      DimensionType type = registerType(access, rl, d);
      ServerWorld overworld = s.overworld();
      NativeWorld nw = new NativeWorld(d, overworld.getSeed());
      XdBiomeSource biomes = new XdBiomeSource(nw, access.<Biome>registryOrThrow(Registry.BIOME_REGISTRY));
      XdChunkGenerator gen = new XdChunkGenerator(biomes, nw);
      DerivedWorldInfo info = new DerivedWorldInfo(s.getWorldData(), s.getWorldData().overworldData());
      ServerWorld world =
          new ServerWorld(
              s,
              Util.backgroundExecutor(),
              s.storageSource,
              info,
              worldKey,
              type,
              new QuietProgress(),
              gen,
              false,
              overworld.getSeed(),
              ImmutableList.<net.minecraft.world.spawner.ISpecialSpawner>of(),
              false);
      overworld.getWorldBorder().addListener(new IBorderListener.Impl(world.getWorldBorder()));
      s.forgeGetWorldMap().put(worldKey, world);
      s.markWorldsDirty();
      MinecraftForge.EVENT_BUS.post(new WorldEvent.Load(world));
      worlds.put(id, world);
      reinstateForcedChunks(world);
      tracker.created(id, "ServerWorld " + rl + " added to the server, folder dimensions/" + id.namespace() + "/" + id.path());
      // Prove the generator works before reporting the dimension as loaded.
      int[] sp = nw.findSpawn();
      world.getChunk(sp[0] >> 4, sp[2] >> 4);
      tracker.loaded(
          id,
          "chunk " + (sp[0] >> 4) + "," + (sp[2] >> 4) + " generated, spawn " + sp[0] + " " + sp[1] + " " + sp[2]);
    } catch (Throwable t) {
      tracker.failed(id, t.toString(), t);
    }
  }

  /** Vanilla does this for its own worlds when it prepares them. Forced chunks are saved, tickets are not. */
  private static void reinstateForcedChunks(ServerWorld world) {
    ForcedChunksSaveData forced = world.getDataStorage().get(ForcedChunksSaveData::new, "chunks");
    if (forced == null) return;
    it.unimi.dsi.fastutil.longs.LongIterator it = forced.getChunks().iterator();
    while (it.hasNext()) world.getChunkSource().updateChunkForced(new ChunkPos(it.nextLong()), true);
    net.minecraftforge.common.world.ForgeChunkManager.reinstatePersistentChunks(world, forced);
  }

  /** Adds the dimension type to the server registry, or reuses it when this id exists already. */
  private DimensionType registerType(DynamicRegistries access, ResourceLocation rl, Dimension d) {
    MutableRegistry<DimensionType> reg = access.registryOrThrow(Registry.DIMENSION_TYPE_REGISTRY);
    RegistryKey<DimensionType> key = RegistryKey.create(Registry.DIMENSION_TYPE_REGISTRY, rl);
    DimensionType existing = reg.get(key);
    if (existing != null) return existing;
    return reg.register(key, toType(d), Lifecycle.stable());
  }

  static DimensionType toType(Dimension d) {
    dev.xdpxi.xdlib.api.v7.dimension.DimensionType t = d.type;
    Long fixed = d.time.fixedTime;
    String tag = t.infiniburn.startsWith("#") ? t.infiniburn.substring(1) : t.infiniburn;
    return new XdDimensionType(
        fixed == null ? OptionalLong.empty() : OptionalLong.of(fixed.longValue()),
        t.hasSkylight,
        t.hasCeiling,
        t.ultrawarm,
        t.natural,
        t.coordinateScale,
        t.piglinSafe,
        t.bedWorks,
        t.respawnAnchorWorks,
        t.hasRaids,
        Math.min(256, t.logicalHeight),
        new ResourceLocation(tag),
        new ResourceLocation(t.effects),
        (float) t.ambientLight);
  }

  // ---- lookup and teleport ----

  /** The live world of a dimension, or null. Works for vanilla ids too. */
  static ServerWorld worldOf(MinecraftServer s, DimensionId id) {
    return s.getLevel(RegistryKey.create(Registry.DIMENSION_REGISTRY, new ResourceLocation(id.namespace(), id.path())));
  }

  @Override
  public boolean teleport(Object entity, DimensionId id, final double x, final double y, final double z) {
    if (!(entity instanceof Entity)) return false;
    final Entity e = (Entity) entity;
    MinecraftServer s = e.getServer();
    if (s == null) return false;
    final ServerWorld dest = worldOf(s, id);
    if (dest == null) {
      log.warn("[Dimensions] Teleport to {} failed: the dimension is not loaded ({}).", id, state(id));
      return false;
    }
    Runnable run =
        new Runnable() {
          @Override
          public void run() {
            move(e, dest, x, y, z);
          }
        };
    if (s.isSameThread()) run.run();
    else s.execute(run);
    return true;
  }

  @Override
  public boolean teleportToSpawn(Object entity, final DimensionId id) {
    if (!(entity instanceof Entity)) return false;
    final Entity e = (Entity) entity;
    MinecraftServer s = e.getServer();
    if (s == null) return false;
    final ServerWorld dest = worldOf(s, id);
    if (dest == null) return false;
    Runnable run =
        new Runnable() {
          @Override
          public void run() {
            double[] p = spawnOf(dest);
            move(e, dest, p[0], p[1], p[2]);
          }
        };
    if (s.isSameThread()) run.run();
    else s.execute(run);
    return true;
  }

  private static double[] spawnOf(ServerWorld world) {
    int x;
    int y;
    int z;
    if (world.getChunkSource().getGenerator() instanceof XdChunkGenerator) {
      int[] sp = ((XdChunkGenerator) world.getChunkSource().getGenerator()).world().findSpawn();
      x = sp[0];
      y = sp[1];
      z = sp[2];
      world.getChunk(x >> 4, z >> 4);
    } else {
      BlockPos bp = world.getSharedSpawnPos();
      x = bp.getX();
      z = bp.getZ();
      world.getChunk(x >> 4, z >> 4);
      y = world.getHeight(Heightmap.Type.MOTION_BLOCKING, x, z);
    }
    return new double[] {x + 0.5, y, z + 0.5};
  }

  private static void move(Entity e, ServerWorld dest, final double x, final double y, final double z) {
    dest.getChunk((int) Math.floor(x) >> 4, (int) Math.floor(z) >> 4); // Generate before arriving.
    if (e instanceof ServerPlayerEntity) {
      ((ServerPlayerEntity) e).teleportTo(dest, x, y, z, e.yRot, e.xRot);
    } else if (e.level == dest) {
      e.teleportTo(x, y, z);
    } else {
      e.changeDimension(
          dest,
          new ITeleporter() {
            @Override
            public PortalInfo getPortalInfo(
                Entity entity, ServerWorld destWorld, Function<ServerWorld, PortalInfo> defaultPortalInfo) {
              return new PortalInfo(new Vector3d(x, y, z), Vector3d.ZERO, entity.yRot, entity.xRot);
            }
          });
    }
  }

  /** Chunk progress listener that does nothing. */
  private static final class QuietProgress implements IChunkStatusListener {
    @Override
    public void updateSpawnPos(ChunkPos pos) {}

    @Override
    public void onStatusChange(ChunkPos pos, ChunkStatus status) {}

    @Override
    public void stop() {}
  }
}
