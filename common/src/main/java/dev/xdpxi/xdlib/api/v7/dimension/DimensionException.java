package dev.xdpxi.xdlib.api.v7.dimension;

/** Thrown when a dimension definition is invalid, cannot be loaded, or cannot be registered. */
public class DimensionException extends RuntimeException {
  private static final long serialVersionUID = 1L;

  public DimensionException(String message) {
    super(message);
  }

  public DimensionException(String message, Throwable cause) {
    super(message, cause);
  }
}
