package dev.xdpxi.xdlib.gradle;

import javax.inject.Inject;
import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Internal;
import org.gradle.api.tasks.TaskAction;
import org.gradle.jvm.toolchain.JavaToolchainService;
import org.gradle.work.DisableCachingByDefault;

/** Builds one target. The nested Gradle build does the up to date checks. */
@DisableCachingByDefault(because = "The nested build does its own caching")
public abstract class BuildTargetTask extends DefaultTask {
  @Internal
  public abstract Property<TargetPlan> getPlan();

  @Inject
  protected abstract JavaToolchainService getToolchains();

  public BuildTargetTask() {
    getOutputs().upToDateWhen(task -> false);
  }

  @TaskAction
  public void build() {
    TargetPlan plan = getPlan().get();
    try {
      new TargetBuilder(getToolchains(), getLogger()).build(plan);
    } catch (Exception e) {
      throw new GradleException(
          plan.target().id() + " failed: " + e.getMessage() + " Log: " + plan.logFile(), e);
    }
  }
}
