package dev.xdpxi.xdlib.api.v7.config;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface Config {
  /** The config name; also the file name without extension. */
  String name();

  /** The file format. Defaults to {@link ConfigFormat#YAML}. */
  ConfigFormat format() default ConfigFormat.YAML;

  /**
   * The id of the mod that owns the config. The config screen of that mod shows this config. When
   * empty, {@link #name()} is the mod id.
   */
  String modId() default "";
}
