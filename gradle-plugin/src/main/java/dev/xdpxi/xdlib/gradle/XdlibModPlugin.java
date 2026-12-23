package dev.xdpxi.xdlib.gradle;

import java.util.ArrayList;
import java.util.List;
import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.tasks.TaskProvider;

/** Entry point of the {@code dev.xdpxi.xdlib-mod} plugin. */
public class XdlibModPlugin implements Plugin<Project> {
  private static final String GROUP = "xdlib";

  @Override
  public void apply(Project project) {
    project.getPluginManager().apply("base");
    project.getPluginManager().apply("jvm-toolchains");

    XdlibModExtension mod =
        project.getExtensions().create("xdlibMod", XdlibModExtension.class);
    mod.getModId().convention(project.getName().toLowerCase().replaceAll("[^a-z0-9_]", "_"));
    mod.getModName().convention(project.getName());
    mod.getModVersion()
        .convention(project.provider(() -> String.valueOf(project.getVersion())));
    mod.getModDescription().convention("");
    mod.getLicense().convention("All Rights Reserved");
    mod.getArchivesName().convention(project.getName());
    mod.getXdlibVersion().convention(Catalog.DEFAULT_XDLIB_VERSION);
    mod.getXdlibRepository().convention("https://maven.xdpxi.net/releases");

    TaskProvider<BuildAllTask> buildAll =
        project
            .getTasks()
            .register(
                "buildMod",
                BuildAllTask.class,
                task -> {
                  task.setGroup(GROUP);
                  task.setDescription("Builds every configured target.");
                });
    project.getTasks().named("assemble", task -> task.dependsOn(buildAll));

    project
        .getTasks()
        .register(
            "listModTargets",
            task -> {
              task.setGroup(GROUP);
              task.setDescription("Lists every target that XDLib supports.");
              task.doLast(
                  t -> {
                    for (Target target : Catalog.all()) {
                      t.getLogger()
                          .lifecycle(
                              "{}  Java {}  Minecraft {}",
                              String.format("%-18s", target.id()),
                              target.java(),
                              String.join(", ", target.gameVersions()));
                    }
                  });
            });

    mod.getTargets().onAdded(options -> register(project, mod, buildAll, options));
  }

  private void register(
      Project project,
      XdlibModExtension mod,
      TaskProvider<BuildAllTask> buildAll,
      TargetOptions options) {
    Target target = options.getTarget();
    buildAll.configure(
        task -> task.getPlans().add(project.provider(() -> TargetPlan.of(project, mod, options))));
    project
        .getTasks()
        .register(
            target.buildTaskName(),
            BuildTargetTask.class,
            task -> {
              task.setGroup(GROUP);
              task.setDescription("Builds the " + target.id() + " JAR.");
              task.getPlan().set(project.provider(() -> TargetPlan.of(project, mod, options)));
            });
    project
        .getTasks()
        .register(
            target.generateTaskName(),
            GenerateTargetTask.class,
            task -> {
              task.setGroup("xdlib setup");
              task.setDescription(
                  "Writes the Gradle project of " + target.id() + ". An IDE can open it.");
              task.getPlan().set(project.provider(() -> TargetPlan.of(project, mod, options)));
            });
  }

  static List<String> layerNames(TargetOptions options) {
    Target target = options.getTarget();
    List<String> names = new ArrayList<>();
    names.add("main");
    names.add(target.loader().id());
    names.addAll(options.sharedLayers());
    if (!target.loader().isPlugin()) {
      names.add(target.minecraft());
      names.add(target.id());
    }
    return names;
  }
}
