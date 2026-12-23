package dev.xdpxi.xdlib.gradle;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Writes the Gradle project of one target: build script, loader bootstrap classes and mod
 * descriptor.
 */
final class TargetGenerator {
  private static final Pattern TOKEN = Pattern.compile("@([a-zA-Z]+)@");

  private final TargetPlan plan;
  private final Target target;
  private final Path root;

  TargetGenerator(TargetPlan plan) {
    this.plan = plan;
    this.target = plan.target();
    this.root = plan.workDir().toPath();
  }

  void generate() throws IOException {
    // Only generated folders are deleted. The build folder of the nested project stays.
    delete(root.resolve("generated"));
    writeWrapper();
    Map<String, String> tokens = tokens();
    write("settings.gradle", render("build/settings.gradle", tokens));
    write("gradle.properties", "org.gradle.jvmargs=-Xmx3G\n");
    write(
        "build.gradle",
        render("build/" + target.toolchain().template() + ".gradle", tokens)
            + render("build/common.gradle", tokens));
    new Descriptors(plan).write(root.resolve("generated/resources"));
    writeBootstrap();
  }

  private void writeWrapper() throws IOException {
    Path wrapper = root.resolve("gradle/wrapper");
    Files.createDirectories(wrapper);
    try (InputStream jar = resource("wrapper/gradle-wrapper.jar.bin")) {
      Files.copy(
          jar, wrapper.resolve("gradle-wrapper.jar"), StandardCopyOption.REPLACE_EXISTING);
    }
    write(
        "gradle/wrapper/gradle-wrapper.properties",
        "distributionBase=GRADLE_USER_HOME\n"
            + "distributionPath=wrapper/dists\n"
            + "distributionUrl=https\\://services.gradle.org/distributions/gradle-"
            + target.gradleVersion()
            + "-bin.zip\n"
            + "zipStoreBase=GRADLE_USER_HOME\n"
            + "zipStorePath=wrapper/dists\n");
  }

  private Map<String, String> tokens() {
    Map<String, String> t = new LinkedHashMap<>();
    t.put("name", target.id());
    t.put("foojay", target.gradleVersion().startsWith("7") ? "0.8.0" : "1.0.0");
    t.put("minecraft", target.minecraft().equals("26.1") ? "26.1.2" : target.minecraft());
    t.put("platformVersion", target.platformVersion());
    t.put("fabricApi", target.fabricApi());
    t.put("loom", target.minecraft().startsWith("26.4") ? "1.19.7" : "1.17.19");
    t.put(
        "mappings",
        plan.mojangMappings()
            ? "loom.officialMojangMappings()"
            : "\"net.fabricmc:yarn:" + target.mappings() + ":v2\"");
    t.put("java", Integer.toString(target.java()));
    t.put("xdlib", quote("dev.xdpxi:" + target.xdlibArtifact() + ":" + plan.xdlibVersion()));
    t.put("repository", quote(plan.xdlibRepository()));
    t.put("modId", quote(plan.modId()));
    t.put("modVersion", quote(plan.modVersion()));
    t.put(
        "layers",
        plan.layers().stream()
            .map(File::getAbsolutePath)
            .map(TargetGenerator::quote)
            .collect(Collectors.joining(",\n        ")));
    t.put("jarTask", target.toolchain().jarTask());
    t.put("output", quote(plan.outputJar().getAbsolutePath()));
    return t;
  }

  private void writeBootstrap() throws IOException {
    String template = bootstrapTemplate();
    Map<String, String> java = new LinkedHashMap<>();
    java.put("package", bootstrapPackage(plan));
    java.put("entrypoint", plan.entrypoint());
    java.put("modId", javaString(plan.modId()));
    java.put("modName", javaString(plan.modName()));
    java.put("modVersion", javaString(plan.modVersion()));
    java.put("description", javaString(plan.description()));
    java.put(
        "authors",
        plan.authors().stream()
            .map(a -> "\"" + javaString(a) + "\"")
            .collect(Collectors.joining(", ")));

    boolean client = !plan.clientEntrypoint().isEmpty() && !target.loader().isPlugin();
    java.put("clientEntrypoint", plan.clientEntrypoint());
    java.put("clientListener", "");
    java.put("clientMethod", "");
    java.put("clientCall", "");
    if (client) {
      switch (target.toolchain()) {
        case NEOFORGE, LEGACY_FORGE, FORGE_GRADLE5 -> {
          String root = target.loader() == Loader.NEOFORGE ? "net.neoforged" : "net.minecraftforge";
          java.put("setupEvent", root + ".fml.event.lifecycle.FMLClientSetupEvent");
          java.put("clientListener", "bus.addListener(this::onClientSetup);");
          java.put("clientMethod", render("java/client-setup.java", java));
        }
        case RETROFUTURA ->
            java.put("clientCall", render("java/client-legacy.java", java));
        default -> {}
      }
    }

    String folder = "generated/java/" + bootstrapPackage(plan).replace('.', '/') + "/";
    write(folder + "XdlibBootstrap.java", render("java/" + template, java));
    write(folder + "XdlibStart.java", render("java/start.java", java));
    if (client && target.loader() == Loader.FABRIC) {
      write(folder + "XdlibClientBootstrap.java", render("java/fabric-client.java", java));
    }
  }

  private String bootstrapTemplate() {
    return switch (target.toolchain()) {
      case LOOM, LOOM_REMAP -> "fabric.java";
      case NEOFORGE -> "neoforge.java";
      case LEGACY_FORGE, FORGE_GRADLE5 -> "forge.java";
      case RETROFUTURA ->
          target.minecraft().equals("1.7.10") ? "forge-1710.java" : "forge-1122.java";
      case BUKKIT -> "bukkit.java";
      case BUNGEECORD -> "bungeecord.java";
      case VELOCITY -> "velocity.java";
    };
  }

  static String bootstrapPackage(TargetPlan plan) {
    return "xdlibmod.m_" + plan.modId();
  }

  /** Escapes a value for a single quoted Groovy string. */
  static String quote(String value) {
    return "'" + value.replace("\\", "\\\\").replace("'", "\\'").replace("\n", "\\n") + "'";
  }

  /** Escapes a value for the inside of a Java or JSON string. */
  static String javaString(String value) {
    StringBuilder out = new StringBuilder();
    for (int i = 0; i < value.length(); i++) {
      char c = value.charAt(i);
      if (c == '"' || c == '\\') {
        out.append('\\').append(c);
      } else if (c == '\n') {
        out.append("\\n");
      } else if (c < 0x20) {
        out.append(String.format("\\u%04x", (int) c));
      } else {
        out.append(c);
      }
    }
    return out.toString();
  }

  static String render(String template, Map<String, String> tokens) throws IOException {
    String text;
    try (InputStream in = resource("templates/" + template)) {
      text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
    }
    Matcher matcher = TOKEN.matcher(text);
    StringBuilder out = new StringBuilder();
    while (matcher.find()) {
      String value = tokens.get(matcher.group(1));
      // Unknown names stay: Java annotations also start with the @ character.
      matcher.appendReplacement(
          out, Matcher.quoteReplacement(value == null ? matcher.group() : value));
    }
    matcher.appendTail(out);
    return out.toString();
  }

  private static InputStream resource(String name) throws IOException {
    InputStream in = TargetGenerator.class.getClassLoader().getResourceAsStream(name);
    if (in == null) {
      throw new IOException("Plugin resource is missing: " + name);
    }
    return in;
  }

  private void write(String path, String content) throws IOException {
    writeFile(root.resolve(path), List.of(content));
  }

  static void writeFile(Path file, List<String> content) throws IOException {
    Files.createDirectories(file.getParent());
    Files.writeString(file, String.join("", content), StandardCharsets.UTF_8);
  }

  private static void delete(Path folder) throws IOException {
    if (!Files.exists(folder)) {
      return;
    }
    Files.walkFileTree(
        folder,
        new SimpleFileVisitor<>() {
          @Override
          public FileVisitResult visitFile(Path file, BasicFileAttributes attributes)
              throws IOException {
            Files.delete(file);
            return FileVisitResult.CONTINUE;
          }

          @Override
          public FileVisitResult postVisitDirectory(Path dir, IOException error)
              throws IOException {
            Files.delete(dir);
            return FileVisitResult.CONTINUE;
          }
        });
  }
}
