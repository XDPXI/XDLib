package dev.xdpxi.xdlib.api.v7.message;

/** The order in which obfuscated characters become readable. */
public enum ObfuscateMode {
  /** No obfuscation. */
  NONE,
  /** The text stays obfuscated. */
  FULL,
  /** From the first character to the last. */
  LEFT,
  /** From the last character to the first. */
  RIGHT,
  /** From the middle to both ends. */
  CENTER,
  /** In a random order. */
  RANDOM
}
