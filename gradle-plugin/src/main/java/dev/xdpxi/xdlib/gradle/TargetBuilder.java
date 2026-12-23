package dev.xdpxi.xdlib.gradle;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import org.gradle.api.logging.Logger;
import org.gradle.jvm.toolchain.JavaLanguageVersion;
import org.gradle.jvm.toolchain.JavaToolchainService;

/** Starts the nested Gradle build of a target with the Gradle and Java versions that it needs. */
final class TargetBuilder {
  private final JavaToolchainService toolchains;
  private final Logger logger;

  TargetBuilder(JavaToolchainService toolchains, Logger logger) {
    this.toolchains = toolchains;
    this.logger = logger;
  }

  void build(TargetPlan plan) throws IOException, InterruptedException {
    String id = plan.target().id();
    // A JAR from an earlier build must not look like the result of this one.
    Files.deleteIfExists(plan.outputJar().toPath());
    new TargetGenerator(plan).generate();

    File java =
        toolchains
            .launcherFor(
                spec ->
                    spec.getLanguageVersion()
                        .set(JavaLanguageVersion.of(plan.target().gradleJava())))
            .get()
            .getExecutablePath()
            .getAsFile();
    File javaHome = java.getParentFile().getParentFile();

    List<String> command = new ArrayList<>();
    command.add(java.getAbsolutePath());
    command.add("-classpath");
    command.add(new File(plan.workDir(), "gradle/wrapper/gradle-wrapper.jar").getAbsolutePath());
    command.add("org.gradle.wrapper.GradleWrapperMain");
    command.add("xdlibExport");
    command.add("--console=plain");
    if (plan.offline()) {
      command.add("--offline");
    }
    if (plan.stacktrace()) {
      command.add("--stacktrace");
    }

    logger.lifecycle(
        "Building {} (Gradle {}, Java {})",
        id,
        plan.target().gradleVersion(),
        plan.target().java());
    ProcessBuilder processBuilder =
        new ProcessBuilder(command).directory(plan.workDir()).redirectErrorStream(true);
    processBuilder.environment().put("JAVA_HOME", javaHome.getAbsolutePath());

    Files.createDirectories(plan.logFile().getParentFile().toPath());
    Process process = processBuilder.start();
    process.getOutputStream().close();
    try (BufferedReader output =
            new BufferedReader(
                new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8));
        PrintWriter log = new PrintWriter(plan.logFile(), StandardCharsets.UTF_8)) {
      for (String line = output.readLine(); line != null; line = output.readLine()) {
        log.println(line);
        if (line.startsWith("e:") || line.contains("error:") || line.startsWith("* What went")) {
          logger.error("[{}] {}", id, line);
        } else {
          logger.info("[{}] {}", id, line);
        }
      }
      int exit = process.waitFor();
      if (exit != 0) {
        throw new IOException("The Gradle build ended with exit code " + exit + ".");
      }
    } finally {
      process.destroy();
    }
    if (!plan.outputJar().isFile()) {
      throw new IOException("The build made no JAR at " + plan.outputJar() + ".");
    }
    logger.lifecycle("Built {}", plan.outputJar());
  }
}
