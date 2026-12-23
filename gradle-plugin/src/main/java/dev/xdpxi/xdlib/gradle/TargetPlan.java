package dev.xdpxi.xdlib.gradle;

import java.io.File;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import org.gradle.api.GradleException;
import org.gradle.api.Project;

/** Everything that is necessary to build one target, as plain data. */
public record TargetPlan(
    Target target,
    boolean mojangMappings,
    String modId,
    String modName,
    String modVersion,
    String description,
    List<String> authors,
    String license,
    String entrypoint,
    String clientEntrypoint,
    String xdlibVersion,
    String xdlibRepository,
    List<File> layers,
    File workDir,
    File outputJar,
    File logFile,
    boolean offline,
    boolean stacktrace)
    implements Serializable {

  private static final Pattern MOD_ID = Pattern.compile("[a-z][a-z0-9_]{1,63}");
  private static final Pattern CLASS_NAME =
      Pattern.compile("([A-Za-z_$][A-Za-z0-9_$]*\\.)+[A-Za-z_$][A-Za-z0-9_$]*");

  static TargetPlan of(Project project, XdlibModExtension mod, TargetOptions options) {
    Target target = options.getTarget();
    String modId = mod.getModId().get();
    if (!MOD_ID.matcher(modId).matches()) {
      throw new GradleException(
          "xdlibMod.modId \""
              + modId
              + "\" is not valid. Use 2 to 64 lower case letters, digits or underscores."
              + " The first character must be a letter.");
    }
    if (!mod.getEntrypoint().isPresent()) {
      throw new GradleException(
          "xdlibMod.entrypoint is not set. Set it to a class that implements java.lang.Runnable.");
    }
    String entrypoint = className("entrypoint", mod.getEntrypoint().get());
    String client = mod.getClientEntrypoint().getOrElse("");
    if (!client.isEmpty()) {
      className("clientEntrypoint", client);
    }
    String version = mod.getModVersion().get();
    if (version.equals("unspecified")) {
      version = "1.0.0";
    }

    List<File> layers = new ArrayList<>();
    for (String name : XdlibModPlugin.layerNames(options)) {
      layers.add(project.file("src/" + name));
    }
    File build = project.getLayout().getBuildDirectory().get().getAsFile();
    String repository = mod.getXdlibRepository().get();
    if (!repository.contains("://")) {
      repository = project.file(repository).toURI().toString();
    }
    return new TargetPlan(
        target,
        options.usesMojangMappings(),
        modId,
        mod.getModName().get(),
        version,
        mod.getModDescription().get(),
        List.copyOf(mod.getAuthors().get()),
        mod.getLicense().get(),
        entrypoint,
        client,
        mod.getXdlibVersion().get(),
        repository,
        layers,
        new File(build, "xdlib/" + target.id()),
        new File(build, "libs/" + mod.getArchivesName().get() + "-" + target.id() + ".jar"),
        new File(build, "xdlib/logs/" + target.id() + ".log"),
        project.getGradle().getStartParameter().isOffline(),
        project.getGradle().getStartParameter().getShowStacktrace().name().startsWith("ALWAYS"));
  }

  private static String className(String property, String value) {
    if (!CLASS_NAME.matcher(value).matches()) {
      throw new GradleException(
          "xdlibMod." + property + " \"" + value + "\" is not a class name with a package.");
    }
    return value;
  }
}
