package dev.xdpxi.xdlib.api.v7.mixin;

import java.util.List;
import java.util.Set;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * Base class for Mixin config plugins. Every method of {@link IMixinConfigPlugin} has a no-op
 * default, so a plugin only overrides what it needs (usually {@link #shouldApplyMixin}).
 *
 * <p>Requires Mixin and ASM on the classpath at runtime. Do not load this class on platforms
 * without Mixin (Bukkit, BungeeCord, Velocity).
 */
public abstract class SimpleMixinPlugin implements IMixinConfigPlugin {
  @Override
  public void onLoad(String mixinPackage) {}

  @Override
  public String getRefMapperConfig() {
    return null;
  }

  /** Applies every mixin by default. Override to add conditions. */
  @Override
  public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
    return true;
  }

  @Override
  public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}

  @Override
  public List<String> getMixins() {
    return null;
  }

  @Override
  public void preApply(
      String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}

  @Override
  public void postApply(
      String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
}
