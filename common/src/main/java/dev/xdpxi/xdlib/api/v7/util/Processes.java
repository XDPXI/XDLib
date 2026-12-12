package dev.xdpxi.xdlib.api.v7.util;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/** Runs external commands and child JVMs with captured, line-based output. */
public final class Processes {
  private Processes() {}

  /**
   * Outcome of a finished command.
   *
   * @param exitCode the process exit code, or {@code -1} when the command timed out
   * @param output stdout and stderr lines, in arrival order
   * @param timedOut true when the process was killed after the timeout
   */
  public static final class Result {
    private final int exitCode;
    private final List<String> output;
    private final boolean timedOut;

    public Result(int exitCode, List<String> output, boolean timedOut) {
      this.exitCode = exitCode;
      this.output = output;
      this.timedOut = timedOut;
    }

    public int exitCode() {
      return exitCode;
    }

    public List<String> output() {
      return output;
    }

    public boolean timedOut() {
      return timedOut;
    }

    /** Returns true when the command finished in time with exit code 0. */
    public boolean success() {
      return !timedOut && exitCode == 0;
    }
  }

  /**
   * Runs a command, merging stderr into stdout, and waits for it to finish.
   *
   * <p>If {@code JAVA_HOME} is unset or points to a missing directory, it is replaced with the
   * running JVM's home. A stale value makes tools such as the Gradle wrapper fail.
   *
   * @param command the executable and its arguments
   * @param workDir the working directory, or {@code null} for the current one
   * @param timeoutSeconds the time limit; the process is killed when it is exceeded
   * @param lineSink receives each output line as it arrives; may be {@code null}
   */
  public static Result run(
      List<String> command, Path workDir, long timeoutSeconds, Consumer<String> lineSink)
      throws IOException, InterruptedException {
    ProcessBuilder builder = new ProcessBuilder(command);
    builder.redirectErrorStream(true);
    if (workDir != null) builder.directory(workDir.toFile());
    String javaHome = builder.environment().get("JAVA_HOME");
    if (javaHome == null || !Files.isDirectory(Paths.get(javaHome))) {
      builder.environment().put("JAVA_HOME", System.getProperty("java.home"));
    }
    Process process = builder.start();
    List<String> output = Collections.synchronizedList(new ArrayList<>());
    Thread reader =
        new Thread(
            () -> {
              try (BufferedReader in =
                  new BufferedReader(
                      new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = in.readLine()) != null) {
                  output.add(line);
                  if (lineSink != null) lineSink.accept(line);
                }
              } catch (IOException ignored) {
                // The stream closes when the process ends.
              }
            },
            "xdlib-process-reader");
    reader.setDaemon(true);
    reader.start();
    boolean finished = process.waitFor(timeoutSeconds, TimeUnit.SECONDS);
    if (!finished) {
      process.destroyForcibly();
      process.waitFor(5, TimeUnit.SECONDS);
    }
    reader.join(3000);
    List<String> copy;
    synchronized (output) {
      copy = new ArrayList<>(output);
    }
    return new Result(finished ? process.exitValue() : -1, copy, !finished);
  }

  /** Runs the JVM that runs this code with the given arguments, for example {@code -jar x.jar}. */
  public static Result java(List<String> javaArgs, Path workDir, long timeoutSeconds)
      throws IOException, InterruptedException {
    List<String> command = new ArrayList<>();
    command.add(
        Paths.get(System.getProperty("java.home"), "bin", isWindows() ? "java.exe" : "java")
            .toString());
    command.addAll(javaArgs);
    return run(command, workDir, timeoutSeconds, null);
  }

  /**
   * Builds a Gradle wrapper command: the platform wrapper script, then {@code args}, then {@code
   * --no-daemon --console=plain}.
   */
  public static List<String> gradle(Path projectDir, String... args) {
    List<String> command = new ArrayList<>();
    command.add(
        projectDir.resolve(isWindows() ? "gradlew.bat" : "gradlew").toAbsolutePath().toString());
    command.addAll(java.util.Arrays.asList(args));
    command.add("--no-daemon");
    command.add("--console=plain");
    return command;
  }

  /** Returns true when the operating system is Windows. */
  public static boolean isWindows() {
    return System.getProperty("os.name", "").toLowerCase().contains("win");
  }
}
