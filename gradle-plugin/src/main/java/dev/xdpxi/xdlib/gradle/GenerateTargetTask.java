package dev.xdpxi.xdlib.gradle;

import java.io.IOException;
import org.gradle.api.DefaultTask;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.TaskAction;
import org.gradle.work.DisableCachingByDefault;

/** Writes the Gradle project of one target without a build of it. */
@DisableCachingByDefault(because = "Writes a few small files")
public abstract class GenerateTargetTask extends DefaultTask {
  @Input
  public abstract Property<TargetPlan> getPlan();

  @TaskAction
  public void generate() throws IOException {
    new TargetGenerator(getPlan().get()).generate();
    getLogger().lifecycle("Wrote {}", getPlan().get().workDir());
  }
}
