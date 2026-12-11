package dev.xdpxi.xdlib.api.v7.config;

/** File format of a config. Choose it with {@link Config#format()}. */
public enum ConfigFormat {
  /** YAML in {@code config/<name>.yml}. Supports {@link Comment}. This is the default. */
  YAML("yml"),
  /** JSON in {@code config/<name>.json}. JSON has no comments, so {@link Comment} is ignored. */
  JSON("json");

  private final String extension;

  ConfigFormat(String extension) {
    this.extension = extension;
  }

  /** Returns the file extension without the dot. */
  public String extension() {
    return extension;
  }
}
