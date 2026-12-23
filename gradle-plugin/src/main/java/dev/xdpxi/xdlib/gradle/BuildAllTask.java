package dev.xdpxi.xdlib.gradle;

import java.util.ArrayList;
import java.util.List;
import javax.inject.Inject;
import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.provider.ListProperty;
import org.gradle.api.tasks.Internal;
import org.gradle.api.tasks.TaskAction;
import org.gradle.jvm.toolchain.JavaToolchainService;
import org.gradle.work.DisableCachingByDefault;

/** Builds every target in sequence. A failed target does not stop the others. */
@DisableCachingByDefault(because = "The nested builds do their own caching")
public abstract class BuildAllTask extends DefaultTask {
  @Internal
  public abstract ListProperty<TargetPlan> getPlans();

  @Inject
  protected abstract JavaToolchainService getToolchains();

  public BuildAllTask() {
    getOutputs().upToDateWhen(task -> false);
  }

  @TaskAction
  public void build() throws InterruptedException {
    List<TargetPlan> plans = getPlans().get();
    if (plans.isEmpty()) {
      throw new GradleException("No targets. Add them in xdlibMod { targets { ... } }.");
    }
    TargetBuilder builder = new TargetBuilder(getToolchains(), getLogger());
    List<String> failures = new ArrayList<>();
    for (TargetPlan plan : plans) {
      try {
        builder.build(plan);
      } catch (InterruptedException e) {
        throw e;
      } catch (Exception e) {
        getLogger().error("{} failed: {}", plan.target().id(), e.getMessage());
        failures.add(plan.target().id() + " (" + plan.logFile() + ")");
      }
    }
    getLogger()
        .lifecycle("Built {} of {} targets.", plans.size() - failures.size(), plans.size());
    if (!failures.isEmpty()) {
      throw new GradleException("Failed targets:\n  " + String.join("\n  ", failures));
    }
  }
}
