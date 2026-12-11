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
}
