package dev.xdpxi.xdlib.api.v7.particle;

import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.MalformedURLException;
import java.net.Proxy;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.SynchronousQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicReference;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.metadata.IIOMetadata;
import javax.imageio.stream.ImageInputStream;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;

/**
 * A decoded image (PNG, JPEG, BMP or GIF with all its frames) for an {@link ImageEffect}.
 *
 * <p>Files, URLs and data pack images load on a background thread, so the server does not wait. An
 * effect starts to draw when its image is ready. Loaded images stay in a cache of 32 entries.
 */
public final class ParticleImage {
  /** Largest image that loads, in bytes. */
  private static final int MAX_BYTES = 16 * 1024 * 1024;

  /** Largest width times height of an image, so a small file cannot fill the memory. */
  private static final int MAX_PIXELS = 4096 * 4096;

  /** Largest number of pixels of all GIF frames together. */
  private static final long MAX_TOTAL_PIXELS = 4L * MAX_PIXELS;

  private static final int TIMEOUT_MILLIS = 15000;

  /** Longest time of one download with all its redirects. */
  private static final long DOWNLOAD_NANOS = TimeUnit.SECONDS.toNanos(30);

  private static final int MAX_REDIRECTS = 5;
  private static final int MAX_CACHED = 32;

  private static final Map<String, ParticleImage> CACHE =
      new LinkedHashMap<String, ParticleImage>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, ParticleImage> eldest) {
          return size() > MAX_CACHED;
        }
      };

  private static final ExecutorService LOADER = loader("XDLib particle image loader");

  // Downloads have their own thread, so a slow server does not hold up local images.
  private static final ExecutorService DOWNLOADER = loader("XDLib particle image downloader");

  private static volatile boolean allowLocalNetwork;

  /**
   * Threads that talk to web servers. A server that answers very slowly can block a read for a long
   * time, so the downloader stops waiting at the deadline. A blocked thread keeps its place here,
   * and further downloads fail when all places are taken.
   */
  private static final ExecutorService TRANSFERS = transfers();

  /** How long a host that did not answer in time gets no new download. */
  private static final long BACK_OFF_NANOS = TimeUnit.MINUTES.toNanos(5);

  // Hosts that timed out, with the time until which they are refused. So one slow host cannot take
  // all transfer threads.
  static final Map<String, Long> SLOW_HOSTS = new ConcurrentHashMap<>();

  private static volatile Path cacheDirectory = Paths.get("config", "xdlib", "particle_images");

  private volatile BufferedImage[] frames;
  private volatile String error;

  private ParticleImage() {}

  private static ExecutorService loader(String name) {
    ThreadPoolExecutor executor =
        new ThreadPoolExecutor(
            1,
            1,
            30,
            TimeUnit.SECONDS,
            new LinkedBlockingQueue<Runnable>(),
            task -> {
              Thread thread = new Thread(task, name);
              thread.setDaemon(true);
              return thread;
            });
    executor.allowCoreThreadTimeOut(true);
    return executor;
  }

  private static ExecutorService transfers() {
    return new ThreadPoolExecutor(
        0,
        4,
        30,
        TimeUnit.SECONDS,
        new SynchronousQueue<Runnable>(),
        task -> {
          Thread thread = new Thread(task, "XDLib particle image transfer");
          thread.setDaemon(true);
          return thread;
        });
  }

  /** Images that you made yourself. Give more than one to animate them. */
  public static ParticleImage of(BufferedImage... images) {
    if (images.length == 0) {
      throw new IllegalArgumentException("No image");
    }
    ParticleImage image = new ParticleImage();
    image.frames = images.clone();
    return image;
  }

  /** Reads the stream now, on this thread, and closes it. */
  public static ParticleImage read(InputStream in) throws IOException {
    try (InputStream source = in) {
      return of(decode(bytes(source)));
    }
  }

  /** A resource of a mod or plugin jar, for example {@code "/assets/mymod/logo.png"}. */
  public static ParticleImage resource(Class<?> owner, String name) throws IOException {
    InputStream in = owner.getResourceAsStream(name);
    if (in == null) {
      throw new IOException("No resource " + name);
    }
    return read(in);
  }

  /** Loads an {@code http} or {@code https} URL, or else a file path. */
  public static ParticleImage from(String source) {
    return source.startsWith("http://") || source.startsWith("https://")
        ? download(source)
        : file(Paths.get(source));
  }

  /** Loads an image file in the background. */
  public static ParticleImage file(Path path) {
    String key = "file:" + path.toAbsolutePath();
    return load(key, key, LOADER, () -> fileBytes(path));
  }

  /**
   * Downloads an image in the background and keeps a copy in {@link #cacheDirectory}. Do not pass a
   * URL that a player typed: the server connects to it. Addresses of this machine and of the local
   * network are refused, see {@link #allowLocalNetwork(boolean)}.
   */
  public static ParticleImage download(String url) {
    return load(url, redact(url), DOWNLOADER, () -> downloadBytes(url));
  }

  public static boolean allowLocalNetwork() {
    return allowLocalNetwork;
  }

  /** Lets {@link #download} reach loopback and private network addresses. Default false. */
  public static void allowLocalNetwork(boolean allow) {
    allowLocalNetwork = allow;
  }

  /**
   * An image of a data pack or mod: {@code "mymod:images/logo.png"} is the file {@code
   * data/mymod/images/logo.png}. Call it on the server thread.
   */
  public static ParticleImage data(Object world, String id) {
    String key = "data:" + id;
    synchronized (CACHE) {
      ParticleImage cached = CACHE.get(key);
      if (cached != null) {
        return cached;
      }
    }
    try (InputStream in = ParticleEffects.spawner().openData(world, id)) {
      byte[] data = bytes(in);
      return load(key, key, LOADER, () -> data);
    } catch (IOException e) {
      ParticleImage failed = new ParticleImage();
      failed.error = "Cannot read " + id + ": " + e.getMessage();
      return failed;
    }
  }

  public static Path cacheDirectory() {
    return cacheDirectory;
  }

  /** Folder of downloaded images. Default {@code config/xdlib/particle_images}. */
  public static void cacheDirectory(Path directory) {
    cacheDirectory = directory;
  }

  /** Forgets all images in memory. Downloaded files stay. */
  public static void clearCache() {
    synchronized (CACHE) {
      CACHE.clear();
    }
  }

  public boolean isReady() {
    return frames != null;
  }

  /** Why the image did not load, or null. */
  public String error() {
    return error;
  }

  /** Number of frames. 0 until the image is ready. */
  public int frameCount() {
    BufferedImage[] current = frames;
    return current == null ? 0 : current.length;
  }

  BufferedImage frame(int index) {
    return frames[index];
  }

  /** A failure with a message that holds no part of a URL, so it is safe to log. */
  private static final class DownloadException extends IOException {
    private static final long serialVersionUID = 1L;

    DownloadException(String message) {
      super(message);
    }
  }

  /**
   * @param label name of the source in messages, without secrets
   */
  private static ParticleImage load(
      String key, String label, ExecutorService executor, Callable<byte[]> source) {
    synchronized (CACHE) {
      ParticleImage image = CACHE.get(key);
      if (image != null) {
        return image;
      }
      ParticleImage fresh = new ParticleImage();
      CACHE.put(key, fresh);
      executor.execute(() -> {
        try {
          fresh.frames = decode(source.call());
        } catch (Throwable e) {
          // Messages of the JDK can hold the whole URL.
          boolean url = !label.equals(key);
          String reason =
              url && !(e instanceof DownloadException)
                  ? e.getClass().getSimpleName()
                  : String.valueOf(e.getMessage());
          fresh.error = "Cannot load " + label + ": " + reason;
          System.err.println("[XDLib] " + fresh.error);
          // A later call tries again.
          synchronized (CACHE) {
            CACHE.remove(key, fresh);
          }
        }
      });
      return fresh;
    }
  }

  /** The URL without user info, query and fragment, which can hold tokens. */
  static String redact(String url) {
    try {
      URL parsed = new URL(url);
      String port = parsed.getPort() < 0 ? "" : ":" + parsed.getPort();
      return parsed.getProtocol() + "://" + parsed.getHost() + port + parsed.getPath();
    } catch (MalformedURLException e) {
      return "(bad URL)";
    }
  }

  private static byte[] fileBytes(Path path) throws IOException {
    try (InputStream in = Files.newInputStream(path)) {
      return bytes(in);
    }
  }

  private static byte[] downloadBytes(String url) throws IOException, NoSuchAlgorithmException {
    Path file = cacheDirectory.resolve(hash(url));
    if (Files.isRegularFile(file)) {
      return fileBytes(file);
    }
    byte[] data = transfer(new URL(url));
    Files.createDirectories(cacheDirectory);
    // Write to a temporary file, so a failed download leaves no broken cache entry.
    Path part = Files.createTempFile(cacheDirectory, "download", ".part");
    try (OutputStream out = Files.newOutputStream(part)) {
      out.write(data);
    }
    Files.move(part, file, StandardCopyOption.REPLACE_EXISTING);
    return data;
  }

  /** One name for each way to write a host. */
  private static String hostKey(URL url) {
    String host = url.getHost().toLowerCase(Locale.ROOT);
    return host.endsWith(".") ? host.substring(0, host.length() - 1) : host;
  }

  private static byte[] transfer(URL url) throws IOException {
    AtomicReference<HttpURLConnection> active = new AtomicReference<>();
    return withDeadline(
        TRANSFERS,
        DOWNLOAD_NANOS,
        () -> fetch(url, active),
        () -> {
          // Only the host that was asked for. A redirect must not get another host refused.
          SLOW_HOSTS.put(hostKey(url), System.nanoTime() + BACK_OFF_NANOS);
          HttpURLConnection connection = active.get();
          if (connection == null) {
            return;
          }
          // disconnect() can block, so it must not hold up the downloader.
          Thread closer = new Thread(connection::disconnect, "XDLib particle image closer");
          closer.setDaemon(true);
          closer.start();
        });
  }

  /** Runs the task on the executor and gives up after the time limit, also if the task hangs. */
  static byte[] withDeadline(
      ExecutorService executor, long nanos, Callable<byte[]> task, Runnable onTimeout)
      throws IOException {
    Future<byte[]> result;
    try {
      result = executor.submit(task);
    } catch (RejectedExecutionException e) {
      throw new DownloadException("Too many downloads hang");
    }
    try {
      return result.get(nanos, TimeUnit.NANOSECONDS);
    } catch (TimeoutException e) {
      result.cancel(true);
      onTimeout.run();
      throw new DownloadException("Download took too long");
    } catch (InterruptedException e) {
      result.cancel(true);
      Thread.currentThread().interrupt();
      throw new DownloadException("Download interrupted");
    } catch (ExecutionException e) {
      if (e.getCause() instanceof IOException) {
        throw (IOException) e.getCause();
      }
      throw new DownloadException(e.getCause().getClass().getSimpleName());
    }
  }

  /** Follows redirects by hand, so that every address is checked. */
  private static byte[] fetch(URL url, AtomicReference<HttpURLConnection> active)
      throws IOException {
    long deadline = System.nanoTime() + DOWNLOAD_NANOS;
    URL next = url;
    for (int redirects = 0; redirects <= MAX_REDIRECTS; redirects++) {
      // Each hop, so that a redirect cannot reach a host that is refused.
      Long until = SLOW_HOSTS.get(hostKey(next));
      if (until != null && System.nanoTime() - until < 0) {
        throw new DownloadException("The host did not answer in time a short while ago");
      }
      checkAddress(next);
      long left = TimeUnit.NANOSECONDS.toMillis(deadline - System.nanoTime());
      if (left <= 0) {
        throw new DownloadException("Download took too long");
      }
      // A proxy would connect to an address that was not checked.
      HttpURLConnection connection =
          (HttpURLConnection)
              (allowLocalNetwork ? next.openConnection() : next.openConnection(Proxy.NO_PROXY));
      active.set(connection);
      connection.setInstanceFollowRedirects(false);
      connection.setConnectTimeout((int) Math.min(TIMEOUT_MILLIS, left));
      connection.setReadTimeout((int) Math.min(TIMEOUT_MILLIS, left));
      try {
        int status = connection.getResponseCode();
        if (status >= 300 && status < 400) {
          String location = connection.getHeaderField("Location");
          if (location == null) {
            throw new DownloadException("HTTP " + status + " without a location");
          }
          next = new URL(next, location);
          continue;
        }
        if (status != HttpURLConnection.HTTP_OK) {
          throw new DownloadException("HTTP " + status);
        }
        try (InputStream in = connection.getInputStream()) {
          return bytes(in, deadline);
        }
      } finally {
        connection.disconnect();
      }
    }
    throw new DownloadException("Too many redirects");
  }

  private static void checkAddress(URL url) throws IOException {
    if (!url.getProtocol().equals("http") && !url.getProtocol().equals("https")) {
      throw new DownloadException("Not an http URL");
    }
    if (allowLocalNetwork) {
      return;
    }
    // The JDK keeps this answer for a short time, so the connection normally uses the same address.
    // This is not a complete defence against DNS rebinding.
    for (InetAddress address : InetAddress.getAllByName(url.getHost())) {
      if (!isPublic(address)) {
        throw new DownloadException("Local network address refused");
      }
    }
  }

  /** True for addresses of the public internet only. */
  static boolean isPublic(InetAddress address) {
    if (address.isLoopbackAddress()
        || address.isLinkLocalAddress()
        || address.isSiteLocalAddress()
        || address.isAnyLocalAddress()
        || address.isMulticastAddress()) {
      return false;
    }
    byte[] raw = address.getAddress();
    int first = raw[0] & 0xFF;
    int second = raw[1] & 0xFF;
    if (raw.length == 4) {
      return first != 0
          && first < 240
          && !(first == 100 && second >= 64 && second < 128)
          && !(first == 192 && second == 0 && raw[2] == 0)
          && !(first == 198 && (second == 18 || second == 19));
    }
    // Only global unicast (2000::/3), without the tunnels that carry an IPv4 address.
    boolean teredo = first == 0x20 && second == 0x01 && raw[2] == 0 && raw[3] == 0;
    boolean sixToFour = first == 0x20 && second == 0x02;
    return (first & 0xE0) == 0x20 && !teredo && !sixToFour;
  }

  private static String hash(String text) throws NoSuchAlgorithmException {
    byte[] digest = MessageDigest.getInstance("SHA-256").digest(text.getBytes());
    StringBuilder name = new StringBuilder();
    for (byte b : digest) {
      name.append(String.format("%02x", b & 0xFF));
    }
    return name.toString();
  }

  private static byte[] bytes(InputStream in) throws IOException {
    return bytes(in, Long.MAX_VALUE);
  }

  private static byte[] bytes(InputStream in, long deadline) throws IOException {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    byte[] buffer = new byte[8192];
    int length;
    while ((length = in.read(buffer)) != -1) {
      out.write(buffer, 0, length);
      if (out.size() > MAX_BYTES) {
        throw new DownloadException("Image is larger than " + MAX_BYTES + " bytes");
      }
      if (deadline != Long.MAX_VALUE && System.nanoTime() - deadline > 0) {
        throw new DownloadException("Download took too long");
      }
    }
    return out.toByteArray();
  }

  private static BufferedImage[] decode(byte[] data) throws IOException {
    try (ImageInputStream in = ImageIO.createImageInputStream(new ByteArrayInputStream(data))) {
      Iterator<ImageReader> readers = ImageIO.getImageReaders(in);
      if (!readers.hasNext()) {
        throw new IOException("Unknown image format");
      }
      ImageReader reader = readers.next();
      try {
        reader.setInput(in);
        checkSize(reader.getWidth(0), reader.getHeight(0));
        if (!reader.getFormatName().equalsIgnoreCase("gif")) {
          return new BufferedImage[] {reader.read(0)};
        }
        return gifFrames(reader);
      } finally {
        reader.dispose();
      }
    }
  }

  private static void checkSize(int width, int height) throws IOException {
    if ((long) width * height > MAX_PIXELS) {
      throw new IOException("Image is too large: " + width + "x" + height);
    }
  }

  /** GIF frames can hold only the changed area, so this draws each one over the previous ones. */
  private static BufferedImage[] gifFrames(ImageReader reader) throws IOException {
    int count = reader.getNumImages(true);
    int width = reader.getWidth(0);
    int height = reader.getHeight(0);
    Node screen = child(reader.getStreamMetadata(), "LogicalScreenDescriptor");
    if (screen != null) {
      width = Math.max(width, number(screen, "logicalScreenWidth"));
      height = Math.max(height, number(screen, "logicalScreenHeight"));
      checkSize(width, height);
    }
    if ((long) width * height * count > MAX_TOTAL_PIXELS) {
      throw new IOException("GIF has too many frames for its size");
    }
    long decoded = 0;
    BufferedImage canvas = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
    List<BufferedImage> frames = new ArrayList<>();
    for (int i = 0; i < count; i++) {
      // A frame can be larger than the screen, so check it before it is decoded.
      int frameWidth = reader.getWidth(i);
      int frameHeight = reader.getHeight(i);
      checkSize(frameWidth, frameHeight);
      decoded += (long) frameWidth * frameHeight;
      if (decoded > MAX_TOTAL_PIXELS) {
        throw new IOException("GIF frames are too large");
      }
      BufferedImage part = reader.read(i);
      IIOMetadata metadata = reader.getImageMetadata(i);
      Node descriptor = child(metadata, "ImageDescriptor");
      Node control = child(metadata, "GraphicControlExtension");
      int x = descriptor == null ? 0 : number(descriptor, "imageLeftPosition");
      int y = descriptor == null ? 0 : number(descriptor, "imageTopPosition");
      String disposal = control == null ? "none" : text(control, "disposalMethod");
      BufferedImage before = disposal.equals("restoreToPrevious") ? copy(canvas) : null;
      Graphics2D graphics = canvas.createGraphics();
      graphics.drawImage(part, x, y, null);
      graphics.dispose();
      frames.add(copy(canvas));
      if (before != null) {
        canvas = before;
      } else if (disposal.equals("restoreToBackgroundColor")) {
        graphics = canvas.createGraphics();
        graphics.setComposite(AlphaComposite.Clear);
        graphics.fillRect(x, y, part.getWidth(), part.getHeight());
        graphics.dispose();
      }
    }
    return frames.toArray(new BufferedImage[0]);
  }

  private static BufferedImage copy(BufferedImage source) {
    BufferedImage copy =
        new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_ARGB);
    Graphics2D graphics = copy.createGraphics();
    graphics.drawImage(source, 0, 0, null);
    graphics.dispose();
    return copy;
  }

  private static Node child(IIOMetadata metadata, String name) {
    if (metadata == null) {
      return null;
    }
    Node root = metadata.getAsTree(metadata.getNativeMetadataFormatName());
    for (Node node = root.getFirstChild(); node != null; node = node.getNextSibling()) {
      if (node.getNodeName().equals(name)) {
        return node;
      }
    }
    return null;
  }

  private static String text(Node node, String attribute) {
    NamedNodeMap attributes = node.getAttributes();
    Node value = attributes.getNamedItem(attribute);
    return value == null ? "" : value.getNodeValue();
  }

  private static int number(Node node, String attribute) {
    String value = text(node, attribute);
    return value.isEmpty() ? 0 : Integer.parseInt(value);
  }
}
