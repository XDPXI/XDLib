package dev.xdpxi.xdlib.gradle;

import javax.inject.Inject;
import org.gradle.api.Action;
import org.gradle.api.model.ObjectFactory;
import org.gradle.api.provider.ListProperty;
import org.gradle.api.provider.Property;

/** The {@code xdlibMod} block. */
public abstract class XdlibModExtension {
  private final TargetsSpec targets;

  /** Gradle makes the objects, so that Groovy build scripts can use blocks on them. */
  @Inject
  public XdlibModExtension(ObjectFactory objects) {
    targets = objects.newInstance(TargetsSpec.class);
  }

  /** Mod id: lower case letters, digits and underscores. */
  public abstract Property<String> getModId();

  public abstract Property<String> getModName();

  public abstract Property<String> getModVersion();

  public abstract Property<String> getModDescription();

  public abstract ListProperty<String> getAuthors();

  public abstract Property<String> getLicense();

  /** Class that implements {@link Runnable} or {@code Consumer<Object>}. */
  public abstract Property<String> getEntrypoint();

  /** Optional class for client start. Ignored by server and proxy plugins. */
  public abstract Property<String> getClientEntrypoint();

  /** Base name of the output JARs. */
  public abstract Property<String> getArchivesName();

  public abstract Property<String> getXdlibVersion();

  /** Maven repository that holds XDLib. */
  public abstract Property<String> getXdlibRepository();

  public TargetsSpec getTargets() {
    return targets;
  }

  public void targets(Action<? super TargetsSpec> action) {
    action.execute(targets);
  }
}
