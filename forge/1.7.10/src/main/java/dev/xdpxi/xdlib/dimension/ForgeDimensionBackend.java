package dev.xdpxi.xdlib.dimension;

import static dev.xdpxi.xdlib.Common.log;

import cpw.mods.fml.common.Loader;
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
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.Teleporter;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;

/**
 * Dimension backend for Forge 1.7.10, on Forge's own dimension API.
 *
 * <ol>
 *   <li>At {@code FMLServerStartingEvent} the overworld exists, so the save folder is known. Each
 *       dimension gets a numeric id, kept in {@code <world>/xdlib_dimension_ids.properties} so the
 *       same dimension has the same {@code DIM<id>} folder after every restart. An id that another
 *       mod registered is never reused: the next free id above 99 is taken and stored.
 *   <li>{@code DimensionManager.registerProviderType} ties a provider type to {@link
 *       XdWorldProvider}, and {@code DimensionManager.registerDimension} makes the id known.
 *   <li>{@code DimensionManager.initDimension} creates the {@code WorldServer} at once. Forge
 *       creates it again on demand if it was unloaded because nobody stood in it.
 *   <li>Chunks come from {@link XdChunkProvider}. Data goes to {@code DIM<id>/region} and is saved
 *       with the world.
 * </ol>
 *
 * <p>Metadata {@code xdlib.keepLoaded=true} keeps the dimension loaded when nobody is in it.
 * Without it Forge unloads an empty dimension and loads it again on demand (data is saved).
 *
 * <p>Limits of 1.7.10: build height is 0 to 255, block ids map to 1.7.10 blocks (no deepslate,
 * copper or amethyst), vanilla structures are not generated.
 */
public final class ForgeDimensionBackend implements DimensionBackend {
  /** What the world provider needs from a live dimension. */
  public static final class Live {
    private final Dimension def;
    private volatile NativeWorld nw;

    Live(Dimension def) {
      this.def = def;
    }

    public Dimension def() {
      return def;
    }

    public NativeWorld nativeWorld(long worldSeed) {
      NativeWorld n = nw;
      if (n == null) {
        synchronized (this) {
          if (nw == null) nw = new NativeWorld(NativeWorld.withHeightLimit(def, 0, 256), worldSeed);
          n = nw;
        }
      }
      return n;
    }
  }

  private static final Map<Integer, Live> BY_NUMERIC_ID =
      new java.util.concurrent.ConcurrentHashMap<Integer, Live>();

  static Live liveFor(int numericId) {
    return BY_NUMERIC_ID.get(Integer.valueOf(numericId));
  }

  private final Path configDir =
      Loader.instance().getConfigDir().toPath().resolve("xdlib").resolve("dimensions");
  private final Map<DimensionId, Dimension> defs = new LinkedHashMap<DimensionId, Dimension>();
  private final Map<DimensionId, Integer> numericIds = new LinkedHashMap<DimensionId, Integer>();
  private final DimensionTracker tracker = new DimensionTracker();
  private volatile MinecraftServer server;

  @Override
  public String name() {
    return "forge-1.7.10";
  }

  @Override
  public Capabilities capabilities() {
    return new Capabilities(
        EnumSet.of(Feature.LIVE_CREATION, Feature.ALL_NOISE_TYPES, Feature.COORDINATE_SCALE),
        "Live worlds through Forge's DimensionManager. Height is 0 to 255. Block ids map to 1.7.10"
            + " blocks. Custom biomes, structures, per dimension game rules and weather control are"
            + " not available on 1.7.10.");
  }

  @Override
  public Path dimensionConfigDir() {
    return configDir;
  }

  @Override
  public synchronized ApplyReport apply(Collection<Dimension> all) {
    ApplyReport r = new ApplyReport();
    for (final Dimension d : all) {
      DimensionId id = d.id();
      if (defs.containsKey(id)) continue;
      defs.put(id, d);
      tracker.defined(id);
      for (String w : unsupported(d)) r.warnings.add(id + ": " + w);
      final MinecraftServer s = server;
      if (s != null) {
        r.messages.add(id + ": server is running, creating the world now.");
        ServerTasks.execute(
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
      out.add("Minecraft 1.7.10 builds from y 0 to 255. The height range is cut to that.");
    if (!d.gameRules.isEmpty())
      out.add("per dimension game rules are ignored on Minecraft 1.7.10.");
    if (d.weather.behavior != WeatherSettings.Behavior.VANILLA)
      out.add("weather control is ignored on Minecraft 1.7.10. The overworld weather applies.");
    if (!d.worldGen.structures.custom.isEmpty())
      out.add("custom structures are not placed on Minecraft 1.7.10.");
    if (d.worldGen.structures.vanillaEnabled)
      out.add("vanilla structures are not generated in XDLib dimensions on Minecraft 1.7.10.");
    return out;
  }

  @Override
  public boolean unload(DimensionId id) {
    Integer n;
    synchronized (this) {
      n = numericIds.get(id);
    }
    if (n == null || server == null) return false;
    DimensionManager.unloadWorld(n.intValue());
    return true;
  }

  @Override
  public synchronized DimensionState state(DimensionId id) {
    Integer n = numericIds.get(id);
    if (n == null) return tracker.state(id);
    if (DimensionManager.getWorld(n.intValue()) != null) return DimensionState.LOADED;
    DimensionState s = tracker.state(id);
    return s == DimensionState.LOADED ? DimensionState.CREATED : s;
  }

  @Override
  public String stateNote(DimensionId id) {
    return tracker.note(id);
  }

  // ---- lifecycle ----

  /** Call from {@code FMLServerStartingEvent}. */
  public synchronized void onServerStarting(MinecraftServer s) {
    server = s;
    ServerTasks.hook();
    ServerTasks.setServerThread(Thread.currentThread());
    for (Dimension d : defs.values()) create(s, d);
  }

  /** Call from {@code FMLServerStoppedEvent}. Forge keeps its dimension table between worlds. */
  public synchronized void onServerStopped() {
    for (Map.Entry<DimensionId, Integer> e : numericIds.entrySet()) {
      int n = e.getValue().intValue();
      try {
        if (DimensionManager.isDimensionRegistered(n)) DimensionManager.unregisterDimension(n);
        DimensionManager.unregisterProviderType(n);
      } catch (RuntimeException ex) {
        log.warn("[Dimensions] Could not unregister {}: {}", e.getKey(), ex.toString());
      }
      BY_NUMERIC_ID.remove(e.getValue());
    }
    numericIds.clear();
    server = null;
    for (DimensionId id : defs.keySet()) tracker.defined(id);
  }

  private synchronized void create(MinecraftServer s, Dimension d) {
    DimensionId id = d.id();
    if (numericIds.containsKey(id)) return;
    try {
      int n = assignNumericId(id);
      BY_NUMERIC_ID.put(Integer.valueOf(n), new Live(d));
      if (!DimensionManager.registerProviderType(
          n, XdWorldProvider.class, "true".equals(d.metadata.get("xdlib.keepLoaded"))))
        throw new IllegalStateException(
            "Provider type id " + n + " is already used by another mod.");
      DimensionManager.registerDimension(n, n);
      numericIds.put(id, Integer.valueOf(n));
      tracker.created(
          id, "dimension id " + n + " registered with DimensionManager, folder DIM" + n);
      DimensionManager.initDimension(n);
      WorldServer w = DimensionManager.getWorld(n);
      if (w == null) {
        tracker.failed(
            id, "DimensionManager.initDimension(" + n + ") did not create a world", null);
        return;
      }
      int[] sp = liveFor(n).nativeWorld(w.getSeed()).findSpawn();
      w.getChunkFromChunkCoords(sp[0] >> 4, sp[2] >> 4);
      tracker.loaded(
          id,
          "dimension id "
              + n
              + ", chunk "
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

  // ---- ids ----

  private File idFile() {
    File root = DimensionManager.getCurrentSaveRootDirectory();
    if (root == null) throw new IllegalStateException("The world folder is not known yet.");
    return new File(root, "xdlib_dimension_ids.properties");
  }

  private int assignNumericId(DimensionId id) throws IOException {
    File f = idFile();
    Properties p = new Properties();
    if (f.isFile()) {
      FileInputStream in = new FileInputStream(f);
      try {
        p.load(in);
      } finally {
        in.close();
      }
    }
    String key = id.toString();
    if (p.getProperty(key) != null) {
      int saved = Integer.parseInt(p.getProperty(key).trim());
      if (!DimensionManager.isDimensionRegistered(saved)) return saved;
      throw new IllegalStateException(
          "Dimension id "
              + saved
              + " is saved for "
              + id
              + " but another mod registered it. Remove that mod or delete "
              + f
              + " and move the DIM"
              + saved
              + " folder by hand.");
    }
    int n = 100;
    while (DimensionManager.isDimensionRegistered(n) || p.containsValue(String.valueOf(n))) n++;
    p.setProperty(key, String.valueOf(n));
    FileOutputStream out = new FileOutputStream(f);
    try {
      p.store(out, "XDLib dimension ids of this world. Do not edit while the server runs.");
    } finally {
      out.close();
    }
    return n;
  }

  // ---- lookup and teleport ----

  /** The live world of a dimension, loading it again when Forge unloaded it. Null when unknown. */
  synchronized WorldServer worldOf(DimensionId id) {
    int n;
    if ("minecraft".equals(id.namespace())) {
      if (id.path().equals("overworld")) n = 0;
      else if (id.path().equals("the_nether")) n = -1;
      else if (id.path().equals("the_end")) n = 1;
      else return null;
    } else {
      Integer boxed = numericIds.get(id);
      if (boxed == null) return null;
      n = boxed.intValue();
    }
    WorldServer w = DimensionManager.getWorld(n);
    if (w == null && DimensionManager.isDimensionRegistered(n)) {
      DimensionManager.initDimension(n);
      w = DimensionManager.getWorld(n);
    }
    return w;
  }

  @Override
  public boolean teleport(
      Object entity, DimensionId id, final double x, final double y, final double z) {
    if (!(entity instanceof Entity)) return false;
    final Entity e = (Entity) entity;
    final WorldServer dest = worldOf(id);
    if (dest == null) {
      log.warn(
          "[Dimensions] Teleport to {} failed: the dimension is not loaded ({}).", id, state(id));
      return false;
    }
    Runnable run =
        new Runnable() {
          @Override
          public void run() {
            move(e, dest, x, y, z);
          }
        };
    if (ServerTasks.onServerThread()) run.run();
    else ServerTasks.execute(run);
    return true;
  }

  @Override
  public boolean teleportToSpawn(Object entity, final DimensionId id) {
    if (!(entity instanceof Entity)) return false;
    final Entity e = (Entity) entity;
    final WorldServer dest = worldOf(id);
    if (dest == null) return false;
    Runnable run =
        new Runnable() {
          @Override
          public void run() {
            double[] p = spawnOf(dest);
            move(e, dest, p[0], p[1], p[2]);
          }
        };
    if (ServerTasks.onServerThread()) run.run();
    else ServerTasks.execute(run);
    return true;
  }

  private double[] spawnOf(WorldServer world) {
    int x;
    int y;
    int z;
    Live live = liveFor(world.provider.dimensionId);
    if (live != null) {
      int[] sp = live.nativeWorld(world.getSeed()).findSpawn();
      x = sp[0];
      y = sp[1];
      z = sp[2];
      world.getChunkFromChunkCoords(x >> 4, z >> 4);
    } else {
      ChunkCoordinates bp = world.getSpawnPoint();
      x = bp.posX;
      z = bp.posZ;
      world.getChunkFromChunkCoords(x >> 4, z >> 4);
      y = world.getTopSolidOrLiquidBlock(x, z);
    }
    return new double[] {x + 0.5, y, z + 0.5};
  }

  /** Puts the entity at the given position instead of searching for a portal. */
  private static final class FixedTeleporter extends Teleporter {
    private final double x;
    private final double y;
    private final double z;

    FixedTeleporter(WorldServer world, double x, double y, double z) {
      super(world);
      this.x = x;
      this.y = y;
      this.z = z;
    }

    @Override
    public void placeInPortal(Entity entity, double px, double py, double pz, float yaw) {
      entity.setLocationAndAngles(x, y, z, entity.rotationYaw, entity.rotationPitch);
      entity.motionX = 0;
      entity.motionY = 0;
      entity.motionZ = 0;
    }

    @Override
    public boolean placeInExistingPortal(
        Entity entity, double px, double py, double pz, float yaw) {
      return false;
    }

    @Override
    public boolean makePortal(Entity entity) {
      return false;
    }
  }

  private static void move(Entity e, WorldServer dest, double x, double y, double z) {
    dest.getChunkFromChunkCoords(
        (int) Math.floor(x) >> 4, (int) Math.floor(z) >> 4); // Generate before arriving.
    if (e.worldObj == dest) {
      if (e instanceof EntityPlayerMP)
        ((EntityPlayerMP) e)
            .playerNetServerHandler.setPlayerLocation(x, y, z, e.rotationYaw, e.rotationPitch);
      else e.setLocationAndAngles(x, y, z, e.rotationYaw, e.rotationPitch);
      return;
    }
    MinecraftServer s = MinecraftServer.getServer();
    WorldServer old = (WorldServer) e.worldObj;
    Teleporter t = new FixedTeleporter(dest, x, y, z);
    if (e instanceof EntityPlayerMP) {
      s.getConfigurationManager()
          .transferPlayerToDimension((EntityPlayerMP) e, dest.provider.dimensionId, t);
    } else {
      // Forge 1.7.10 re-spawns the same object and leaves it in the old entity list. A copy made
      // from NBT (the way saving does it) moves the entity cleanly.
      net.minecraft.nbt.NBTTagCompound tag = new net.minecraft.nbt.NBTTagCompound();
      if (!e.writeToNBTOptional(tag)) {
        log.warn("[Dimensions] Entity {} cannot be saved to NBT, it is not moved.", e);
        return;
      }
      Entity copy = net.minecraft.entity.EntityList.createEntityFromNBT(tag, dest);
      if (copy == null) {
        log.warn("[Dimensions] Entity {} cannot be rebuilt from NBT, it is not moved.", e);
        return;
      }
      copy.setLocationAndAngles(x, y, z, e.rotationYaw, e.rotationPitch);
      dest.spawnEntityInWorld(copy);
      old.removeEntity(e);
    }
  }
}
