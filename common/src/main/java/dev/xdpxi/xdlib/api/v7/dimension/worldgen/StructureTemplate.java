package dev.xdpxi.xdlib.api.v7.dimension.worldgen;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Base64;

/**
 * A structure template in vanilla {@code .nbt} format, from a file, a classpath resource or inline
 * bytes. Create .nbt files with a structure block in game.
 */
public class StructureTemplate {
  /** File path, absolute or relative to the server or game folder. */
  public String file;

  /** Classpath resource path, such as {@code /data/mymod/structures/tower.nbt}. */
  public String resource;

  /** Base64 of the .nbt bytes. */
  public String base64;

  /** Relative chance in a pool with several templates. */
  public int weight = 1;

  public static StructureTemplate ofFile(String path) {
    StructureTemplate t = new StructureTemplate();
    t.file = path;
    return t;
  }

  public static StructureTemplate ofResource(String path) {
    StructureTemplate t = new StructureTemplate();
    t.resource = path;
    return t;
  }

  public static StructureTemplate ofBytes(byte[] nbt) {
    StructureTemplate t = new StructureTemplate();
    t.base64 = Base64.getEncoder().encodeToString(nbt);
    return t;
  }

  public StructureTemplate weight(int v) {
    weight = v;
    return this;
  }

  /** Reads the .nbt bytes. */
  public byte[] bytes() throws IOException {
    if (base64 != null) return Base64.getDecoder().decode(base64);
    if (file != null) {
      Path p = Paths.get(file);
      return Files.readAllBytes(p);
    }
    if (resource != null) {
      String r = resource.startsWith("/") ? resource.substring(1) : resource;
      ClassLoader cl = Thread.currentThread().getContextClassLoader();
      InputStream in = cl == null ? null : cl.getResourceAsStream(r);
      if (in == null) in = StructureTemplate.class.getClassLoader().getResourceAsStream(r);
      if (in == null) throw new IOException("Structure resource not found: " + resource);
      try {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        return out.toByteArray();
      } finally {
        in.close();
      }
    }
    throw new IOException("Structure template has no file, resource or bytes");
  }

  /** True when the source is set. Does not check that it can be read. */
  public boolean hasSource() {
    return file != null || resource != null || base64 != null;
  }
}
