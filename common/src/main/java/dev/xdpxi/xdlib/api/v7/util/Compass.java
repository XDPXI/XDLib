package dev.xdpxi.xdlib.api.v7.util;

/**
 * Turns a map offset into words. East is +x and south is +z, as in Minecraft.
 *
 * <pre>{@code
 * Compass.describe(20, -20); // "about 28 blocks north-east"
 * }</pre>
 */
public final class Compass {
  private static final String[] NAMES = {
    "east", "south-east", "south", "south-west", "west", "north-west", "north", "north-east"
  };

  private Compass() {}

  /** Name of the 8-way direction of the offset ({@code dx}, {@code dz}). {@code east} for 0, 0. */
  public static String direction(int dx, int dz) {
    int index = (int) Math.round(Math.atan2(dz, dx) / (Math.PI / 4));
    return NAMES[Math.floorMod(index, 8)];
  }

  /** Straight-line distance of the offset, rounded to whole blocks. */
  public static int distance(int dx, int dz) {
    return (int) Math.round(Math.sqrt((double) dx * dx + (double) dz * dz));
  }

  /** Text such as {@code "about 24 blocks north-east"} for the offset from one point to another. */
  public static String describe(int dx, int dz) {
    return "about " + distance(dx, dz) + " blocks " + direction(dx, dz);
  }
}
