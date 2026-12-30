package dev.xdpxi.xdlib.api.v7.message;

/**
 * Easing curve of an animation transition. {@code Back} and {@code Elastic} overshoot on purpose.
 */
public enum Easing {
  LINEAR,
  STEP,
  IN_SINE,
  OUT_SINE,
  IN_OUT_SINE,
  IN_QUAD,
  OUT_QUAD,
  IN_OUT_QUAD,
  IN_CUBIC,
  OUT_CUBIC,
  IN_OUT_CUBIC,
  IN_QUART,
  OUT_QUART,
  IN_OUT_QUART,
  IN_QUINT,
  OUT_QUINT,
  IN_OUT_QUINT,
  IN_EXPO,
  OUT_EXPO,
  IN_OUT_EXPO,
  IN_CIRC,
  OUT_CIRC,
  IN_OUT_CIRC,
  IN_BACK,
  OUT_BACK,
  IN_OUT_BACK,
  IN_ELASTIC,
  OUT_ELASTIC,
  IN_OUT_ELASTIC,
  IN_BOUNCE,
  OUT_BOUNCE,
  IN_OUT_BOUNCE;

  private enum Curve {
    SINE,
    QUAD,
    CUBIC,
    QUART,
    QUINT,
    EXPO,
    CIRC,
    BACK,
    ELASTIC,
    BOUNCE
  }

  /** Maps linear progress 0..1 to eased progress. The end points are always 0 and 1. */
  public double apply(double t) {
    if (t <= 0) {
      return 0;
    }
    if (t >= 1) {
      return 1;
    }
    if (this == LINEAR) {
      return t;
    }
    if (this == STEP) {
      return 0;
    }
    int index = ordinal() - IN_SINE.ordinal();
    Curve curve = Curve.values()[index / 3];
    switch (index % 3) {
      case 0:
        return in(curve, t);
      case 1:
        return 1 - in(curve, 1 - t);
      default:
        return t < 0.5 ? in(curve, t * 2) / 2 : 1 - in(curve, (1 - t) * 2) / 2;
    }
  }

  private static double in(Curve curve, double t) {
    switch (curve) {
      case SINE:
        return 1 - Math.cos(t * Math.PI / 2);
      case QUAD:
        return t * t;
      case CUBIC:
        return t * t * t;
      case QUART:
        return t * t * t * t;
      case QUINT:
        return t * t * t * t * t;
      case EXPO:
        return t <= 0 ? 0 : Math.pow(2, 10 * t - 10);
      case CIRC:
        return 1 - Math.sqrt(Math.max(0, 1 - t * t));
      case BACK:
        return t * t * (2.70158 * t - 1.70158);
      case ELASTIC:
        if (t <= 0 || t >= 1) {
          return t <= 0 ? 0 : 1;
        }
        return -Math.pow(2, 10 * t - 10) * Math.sin((t * 10 - 10.75) * (2 * Math.PI / 3));
      default:
        return 1 - bounceOut(1 - t);
    }
  }

  private static double bounceOut(double t) {
    double n = 7.5625;
    double d = 2.75;
    if (t < 1 / d) {
      return n * t * t;
    }
    if (t < 2 / d) {
      t -= 1.5 / d;
      return n * t * t + 0.75;
    }
    if (t < 2.5 / d) {
      t -= 2.25 / d;
      return n * t * t + 0.9375;
    }
    t -= 2.625 / d;
    return n * t * t + 0.984375;
  }
}
