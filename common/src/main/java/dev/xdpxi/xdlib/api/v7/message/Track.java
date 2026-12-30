package dev.xdpxi.xdlib.api.v7.message;

/** A property that a {@link Timeline} animates. */
public enum Track {
  /** Horizontal position in GUI pixels, relative to the anchor. */
  X,
  /** Vertical position in GUI pixels, relative to the anchor. */
  Y,
  /** Rotation around the X axis in degrees. Drawn as the flat squash it projects to. */
  ROTATION_X,
  /** Rotation around the Y axis in degrees. Drawn as the flat squash it projects to. */
  ROTATION_Y,
  /** Rotation in the screen plane in degrees. */
  ROTATION_Z,
  /** Scale factor. 1 is vanilla text size. */
  SIZE,
  /** Text colour as ARGB. Values are blended per channel. */
  COLOR,
  /** Opacity from 0 to 1. */
  ALPHA
}
