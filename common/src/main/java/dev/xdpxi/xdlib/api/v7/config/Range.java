package dev.xdpxi.xdlib.api.v7.config;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Limits a numeric config field. The config screen refuses a value outside the range. The file
 * loader does not check it.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface Range {
  double min() default -Double.MAX_VALUE;

  double max() default Double.MAX_VALUE;
}
