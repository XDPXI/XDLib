package dev.xdpxi.xdlib.legacy;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.slf4j.ILoggerFactory;
import org.slf4j.Logger;

/** Creates one {@link Log4jLogger} for each logger name. */
final class Log4jLoggerFactory implements ILoggerFactory {
  private final ConcurrentMap<String, Logger> loggers = new ConcurrentHashMap<>();

  @Override
  public Logger getLogger(String name) {
    Logger logger = loggers.get(name);
    if (logger == null) {
      logger = new Log4jLogger(name);
      Logger existing = loggers.putIfAbsent(name, logger);
      if (existing != null) {
        logger = existing;
      }
    }
    return logger;
  }
}
