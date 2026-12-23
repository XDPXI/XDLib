package dev.xdpxi.xdlib.gradle;

import java.util.LinkedHashMap;
import java.util.Map;
import org.gradle.api.Action;

/** The {@code targets} block of the DSL. */
public class TargetsSpec {
  private final Map<String, TargetOptions> targets = new LinkedHashMap<>();
  private Action<TargetOptions> listener = options -> {};

  public void fabric(String minecraft) {
    add(Loader.FABRIC, minecraft, options -> {});
  }

  public void fabric(String minecraft, Action<? super TargetOptions> configure) {
    add(Loader.FABRIC, minecraft, configure);
  }

  public void forge(String minecraft) {
    add(Loader.FORGE, minecraft, options -> {});
  }

  public void forge(String minecraft, Action<? super TargetOptions> configure) {
    add(Loader.FORGE, minecraft, configure);
  }

  public void neoforge(String minecraft) {
    add(Loader.NEOFORGE, minecraft, options -> {});
  }

  public void neoforge(String minecraft, Action<? super TargetOptions> configure) {
    add(Loader.NEOFORGE, minecraft, configure);
  }

  public void bukkit() {
    plugin(Loader.BUKKIT, options -> {});
  }

  public void bukkit(Action<? super TargetOptions> configure) {
    plugin(Loader.BUKKIT, configure);
  }

  public void bungeecord() {
    plugin(Loader.BUNGEECORD, options -> {});
  }

  public void bungeecord(Action<? super TargetOptions> configure) {
    plugin(Loader.BUNGEECORD, configure);
  }

  public void velocity() {
    plugin(Loader.VELOCITY, options -> {});
  }

  public void velocity(Action<? super TargetOptions> configure) {
    plugin(Loader.VELOCITY, configure);
  }

  /** Adds every target that XDLib supports. */
  public void all() {
    for (Target target : Catalog.all()) {
      add(target.loader(), target.minecraft(), options -> {});
    }
  }

  private void plugin(Loader loader, Action<? super TargetOptions> configure) {
    add(loader, Catalog.of(loader).get(0).minecraft(), configure);
  }

  private void add(Loader loader, String minecraft, Action<? super TargetOptions> configure) {
    Target target = Catalog.find(loader, minecraft);
    TargetOptions options = targets.get(target.id());
    if (options == null) {
      options = new TargetOptions(target);
      targets.put(target.id(), options);
      configure.execute(options);
      listener.execute(options);
    } else {
      configure.execute(options);
    }
  }

  void onAdded(Action<TargetOptions> action) {
    listener = action;
    targets.values().forEach(action::execute);
  }
}
