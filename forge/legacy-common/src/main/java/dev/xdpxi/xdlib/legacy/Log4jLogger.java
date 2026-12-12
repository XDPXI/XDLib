package dev.xdpxi.xdlib.legacy;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.slf4j.Marker;
import org.slf4j.event.Level;
import org.slf4j.helpers.LegacyAbstractLogger;
import org.slf4j.helpers.MessageFormatter;

/** SLF4J logger that forwards to a Log4j 2 logger. */
final class Log4jLogger extends LegacyAbstractLogger {
  private static final long serialVersionUID = 1L;

  private final transient Logger delegate;

  Log4jLogger(String name) {
    this.name = name;
    this.delegate = LogManager.getLogger(name);
  }

  @Override
  public boolean isTraceEnabled() {
    return delegate.isTraceEnabled();
  }

  @Override
  public boolean isDebugEnabled() {
    return delegate.isDebugEnabled();
  }

  @Override
  public boolean isInfoEnabled() {
    return delegate.isInfoEnabled();
  }

  @Override
  public boolean isWarnEnabled() {
    return delegate.isWarnEnabled();
  }

  @Override
  public boolean isErrorEnabled() {
    return delegate.isErrorEnabled();
  }

  @Override
  protected String getFullyQualifiedCallerName() {
    return null;
  }

  @Override
  protected void handleNormalizedLoggingCall(
      Level level, Marker marker, String messagePattern, Object[] arguments, Throwable throwable) {
    String message = MessageFormatter.basicArrayFormat(messagePattern, arguments);
    switch (level) {
      case TRACE:
        delegate.trace(message, throwable);
        break;
      case DEBUG:
        delegate.debug(message, throwable);
        break;
      case INFO:
        delegate.info(message, throwable);
        break;
      case WARN:
        delegate.warn(message, throwable);
        break;
      default:
        delegate.error(message, throwable);
    }
  }
}
