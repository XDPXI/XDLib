package dev.xdpxi.xdlib.api.v7.dimension.platform;

import dev.xdpxi.xdlib.api.v7.dimension.datapack.FormatProfile;
import dev.xdpxi.xdlib.api.v7.dimension.datapack.McVersion;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Finds the running mod loader with reflection, so the common module needs no loader dependency and
 * the same jar logic works on every Fabric, NeoForge and Forge version. Bukkit is not detected
 * here: the plugin registers its own backend.
 */
public final class PlatformDetector {
  private PlatformDetector() {}

  /** Returns a backend for the running loader, or null when no known loader is present. */
  public static DimensionBackend detect() {
    try {
      DimensionBackend b = fabric();
      if (b != null) return b;
      b = forgeLike("net.neoforged.fml.loading.FMLPaths", "neoforge");
      if (b != null) return b;
      b = forgeLike("net.minecraftforge.fml.loading.FMLPaths", "forge");
      if (b != null) return b;
      if (exists("cpw.mods.fml.common.Loader"))
        return new UnsupportedBackend(
            "forge-1.7.10", "Minecraft 1.7.10 has no data driven dimensions.", null);
      if (exists("net.minecraftforge.fml.common.Loader"))
        return new UnsupportedBackend(
            "forge-1.12.2", "Minecraft 1.12.2 has no data driven dimensions.", null);
    } catch (Throwable t) {
      return new UnsupportedBackend("unknown", "Platform detection failed: " + t, null);
    }
    return null;
  }

  private static boolean exists(String cls) {
    try {
      Class.forName(cls, false, PlatformDetector.class.getClassLoader());
      return true;
    } catch (Throwable t) {
      return false;
    }
  }

  private static DimensionBackend fabric() throws Exception {
    Class<?> loaderClass;
    try {
      loaderClass = Class.forName("net.fabricmc.loader.api.FabricLoader");
    } catch (ClassNotFoundException e) {
      return null;
    }
    Object loader = loaderClass.getMethod("getInstance").invoke(null);
    Path gameDir = (Path) loaderClass.getMethod("getGameDir").invoke(loader);
    Path configDir = (Path) loaderClass.getMethod("getConfigDir").invoke(loader);
    Object env = loaderClass.getMethod("getEnvironmentType").invoke(loader);
    boolean server = String.valueOf(env).equals("SERVER");
    String version = System.getProperty("xdlib.mcversion");
    if (version == null) version = fabricMinecraftVersion(loaderClass, loader);
    return build("fabric", gameDir, configDir, server, version);
  }

  private static String fabricMinecraftVersion(Class<?> loaderClass, Object loader) {
    try {
      Object opt =
          loaderClass.getMethod("getModContainer", String.class).invoke(loader, "minecraft");
      Object container = opt.getClass().getMethod("get").invoke(opt);
      Object meta = container.getClass().getMethod("getMetadata").invoke(container);
      Object v = meta.getClass().getMethod("getVersion").invoke(meta);
      return (String) v.getClass().getMethod("getFriendlyString").invoke(v);
    } catch (Throwable t) {
      return null;
    }
  }

  private static DimensionBackend forgeLike(String pathsClass, String name) throws Exception {
    Class<?> paths;
    try {
      paths = Class.forName(pathsClass);
    } catch (ClassNotFoundException e) {
      return null;
    }
    Path gameDir = enumPath(paths, "GAMEDIR");
    Path configDir = enumPath(paths, "CONFIGDIR");
    boolean server = !exists("net.minecraft.client.Minecraft");
    String version = System.getProperty("xdlib.mcversion");
    if (version == null)
      version = forgeMinecraftVersion(pathsClass.replace(".FMLPaths", ".FMLLoader"));
    if (version == null) version = sharedConstantsVersion();
    if (version == null && exists("net.minecraft.world.World")) {
      // Forge 1.16.5 uses MCP class names and has no data driven dimensions this library can write.
      return new UnsupportedBackend(
          "forge-1.16.5",
          "Minecraft 1.16.5 has no data driven dimensions this library can write.",
          null);
    }
    return build(name, gameDir, configDir, server, version);
  }

  private static Path enumPath(Class<?> paths, String constant) throws Exception {
    Object e = null;
    for (Object c : paths.getEnumConstants()) if (c.toString().equals(constant)) e = c;
    if (e == null) throw new NoSuchFieldException(constant);
    return (Path) paths.getMethod("get").invoke(e);
  }

  private static String forgeMinecraftVersion(String loaderClass) {
    try {
      Class<?> c = Class.forName(loaderClass);
      Object info = null;
      // Forge 1.19+ and NeoForge 20.4: static versionInfo().
      try {
        info = c.getMethod("versionInfo").invoke(null);
      } catch (NoSuchMethodException ignored) {
        // Newer NeoForge: the loader is an instance, reached with getCurrent().
        Object loader = c.getMethod("getCurrent").invoke(null);
        try {
          return (String) loader.getClass().getMethod("mcVersion").invoke(loader);
        } catch (NoSuchMethodException ignored2) {
          info = loader.getClass().getMethod("getVersionInfo").invoke(loader);
        }
      }
      Method m = info.getClass().getMethod("mcVersion");
      return (String) m.invoke(info);
    } catch (Throwable t) {
      return null;
    }
  }

  private static String sharedConstantsVersion() {
    try {
      Class<?> c = Class.forName("net.minecraft.SharedConstants");
      Object v = c.getMethod("getCurrentVersion").invoke(null);
      for (String n : new String[] {"getName", "name", "id"}) {
        try {
          Object s = v.getClass().getMethod(n).invoke(v);
          if (s instanceof String && ((String) s).matches("^\\d+\\.\\d+.*")) return (String) s;
        } catch (NoSuchMethodException ignored) {
          // Try the next accessor.
        }
      }
    } catch (Throwable t) {
      // Not available.
    }
    return null;
  }

  private static DimensionBackend build(
      String name, Path gameDir, Path configDir, boolean server, String version) {
    Path cfg =
        (configDir != null ? configDir : gameDir.resolve("config"))
            .resolve("xdlib")
            .resolve("dimensions");
    FormatProfile profile = null;
    if (version != null) {
      try {
        McVersion v = McVersion.parse(version);
        if (v.compareTo(FormatProfile.MIN) < 0)
          return new UnsupportedBackend(
              name + "-" + version,
              "Minecraft "
                  + version
                  + " has no data driven dimensions this library can write (needs 1.19.3+: older versions ignore datapack dimensions).",
              cfg);
        if (v.compareTo(FormatProfile.UNSUPPORTED_FROM) >= 0)
          return new UnsupportedBackend(
              name + "-" + version,
              "Minecraft "
                  + version
                  + " uses a datapack format newer than this library can write (supported up to 26.2.x).",
              cfg);
        profile = FormatProfile.of(v);
      } catch (RuntimeException e) {
        profile = null; // Unknown version string, use the newest known format.
      }
    }
    DatapackBackend.InstallMode mode =
        DatapackBackend.InstallMode.parse(System.getProperty("xdlib.dimensions.install"));
    String export = System.getProperty("xdlib.dimensions.export");
    Path exportDir = export == null || export.trim().isEmpty() ? null : Paths.get(export);
    return new DatapackBackend(name, gameDir, server, profile, cfg, mode, exportDir);
  }
}
