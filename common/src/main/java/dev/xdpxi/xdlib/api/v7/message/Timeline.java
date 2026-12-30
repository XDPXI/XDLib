package dev.xdpxi.xdlib.api.v7.message;

import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Keyframe timeline of one message. All times are seconds from the moment the message appears
 * (after its delay). Transitions on one track must not overlap. Between two transitions a track
 * keeps the end value of the earlier one. Before the first transition it has the start value of
 * that transition.
 *
 * <p>Waves add {@code intensity * cos(speed * time)} on top of a track.
 */
public final class Timeline {

  /** How the times of a transition are measured. */
  enum Span {
    /** {@code start} and {@code end} are seconds from the start of the message. */
    ABSOLUTE,
    /** The transition takes the first {@code end} seconds. */
    INTRO,
    /** The transition takes the last {@code end} seconds. */
    OUTRO
  }

  static final class Transition {
    final Track track;
    final Span span;
    final float start;
    final float end;
    final float from;
    final float to;
    final int fromColor;
    final int toColor;
    final Easing easing;

    /** {@code from} and {@code to} are offsets from the base value of the track. */
    final boolean relative;

    Transition(
        Track track,
        Span span,
        float start,
        float end,
        float from,
        float to,
        int fromColor,
        int toColor,
        Easing easing,
        boolean relative) {
      this.track = track;
      this.span = span;
      this.start = start;
      this.end = end;
      this.from = from;
      this.to = to;
      this.fromColor = fromColor;
      this.toColor = toColor;
      this.easing = easing;
      this.relative = relative;
    }

    float startTime(float length) {
      return span == Span.ABSOLUTE ? start : span == Span.INTRO ? 0 : Math.max(0, length - end);
    }

    float endTime(float length) {
      return span == Span.OUTRO ? length : end;
    }
  }

  static final class Wave {
    final Track track;
    final float intensity;
    final float speed;
    final float start;
    final float end;

    Wave(Track track, float intensity, float speed, float start, float end) {
      this.track = track;
      this.intensity = intensity;
      this.speed = speed;
      this.start = start;
      this.end = end;
    }
  }

  private static final int LIMIT = 256;

  private final List<Transition> transitions = new ArrayList<>();
  private final List<Wave> waves = new ArrayList<>();

  Timeline() {}

  Timeline copy() {
    Timeline t = new Timeline();
    t.transitions.addAll(transitions);
    t.waves.addAll(waves);
    return t;
  }

  /** Animates a track from {@code from} to {@code to} between two times. */
  public Timeline transition(
      Track track, float start, float end, float from, float to, Easing easing) {
    checkNumberTrack(track);
    return add(new Transition(track, Span.ABSOLUTE, start, end, from, to, 0, 0, easing, false));
  }

  /** Animates the text colour between two ARGB values. */
  public Timeline color(float start, float end, int fromArgb, int toArgb, Easing easing) {
    return add(
        new Transition(
            Track.COLOR, Span.ABSOLUTE, start, end, 0, 1, fromArgb, toArgb, easing, false));
  }

  /** Adds a cosine wave to a track between two times. */
  public Timeline wave(Track track, float intensity, float speed, float start, float end) {
    checkNumberTrack(track);
    if (waves.size() >= LIMIT) {
      throw new IllegalStateException("Too many waves");
    }
    waves.add(new Wave(track, intensity, speed, start, end));
    return this;
  }

  /** Adds a cosine wave to a track for the whole message. */
  public Timeline wave(Track track, float intensity, float speed) {
    return wave(track, intensity, speed, 0, Float.MAX_VALUE);
  }

  /** A short rotate and grow kick that starts at {@code time}. */
  public Timeline punch(float time) {
    transition(Track.ROTATION_Z, time, time + 0.1f, 0, 5, Easing.IN_BOUNCE);
    transition(Track.ROTATION_Z, time + 0.1f, time + 0.2f, 5, 0, Easing.OUT_BOUNCE);
    transition(Track.SIZE, time, time + 0.1f, 1, 1.1f, Easing.IN_CUBIC);
    return transition(Track.SIZE, time + 0.1f, time + 0.2f, 1.1f, 1, Easing.OUT_CUBIC);
  }

  Timeline add(Transition t) {
    Objects.requireNonNull(t.track, "track");
    Objects.requireNonNull(t.easing, "easing");
    if (transitions.size() >= LIMIT) {
      throw new IllegalStateException("Too many transitions");
    }
    transitions.add(t);
    return this;
  }

  private static void checkNumberTrack(Track track) {
    if (track == Track.COLOR) {
      throw new IllegalArgumentException("Use color(...) for the colour track");
    }
  }

  /**
   * The transition that controls {@code track} at {@code time}, or {@code null} when none exists.
   */
  private Transition current(Track track, float time, float length) {
    Transition first = null;
    Transition active = null;
    for (Transition t : transitions) {
      if (t.track != track) {
        continue;
      }
      if (first == null || t.endTime(length) < first.endTime(length)) {
        first = t;
      }
      if (time > t.startTime(length)
          && (active == null || t.startTime(length) >= active.startTime(length))) {
        active = t;
      }
    }
    return active != null ? active : first;
  }

  private static double progress(Transition t, float time, float length) {
    float start = t.startTime(length);
    float end = t.endTime(length);
    if (time <= start) {
      return 0;
    }
    if (time >= end) {
      return 1;
    }
    return t.easing.apply((time - start) / (end - start));
  }

  /** Value of a number track. {@code base} is the value the track has without transitions. */
  float value(Track track, float base, float time, float length) {
    float value = base;
    Transition t = current(track, time, length);
    if (t != null) {
      double p = progress(t, time, length);
      value = (float) (t.from + (t.to - t.from) * p) + (t.relative ? base : 0);
    }
    for (Wave w : waves) {
      if (w.track == track && time > w.start && time <= w.end) {
        value += w.intensity * (float) Math.cos(w.speed * time);
      }
    }
    return value;
  }

  int colorValue(int base, float time, float length) {
    Transition t = current(Track.COLOR, time, length);
    if (t == null) {
      return base;
    }
    double p = Math.max(0, Math.min(1, progress(t, time, length)));
    int result = 0;
    for (int shift = 0; shift <= 24; shift += 8) {
      int a = (t.fromColor >>> shift) & 0xFF;
      int b = (t.toColor >>> shift) & 0xFF;
      result |= ((int) Math.round(a + (b - a) * p) & 0xFF) << shift;
    }
    return result;
  }

  void write(DataOutput out) throws IOException {
    out.writeShort(transitions.size());
    for (Transition t : transitions) {
      out.writeByte(t.track.ordinal());
      out.writeByte(t.span.ordinal());
      out.writeFloat(t.start);
      out.writeFloat(t.end);
      out.writeFloat(t.from);
      out.writeFloat(t.to);
      out.writeInt(t.fromColor);
      out.writeInt(t.toColor);
      out.writeByte(t.easing.ordinal());
      out.writeBoolean(t.relative);
    }
    out.writeShort(waves.size());
    for (Wave w : waves) {
      out.writeByte(w.track.ordinal());
      out.writeFloat(w.intensity);
      out.writeFloat(w.speed);
      out.writeFloat(w.start);
      out.writeFloat(w.end);
    }
  }

  void read(DataInput in) throws IOException {
    int count = in.readUnsignedShort();
    for (int i = 0; i < count; i++) {
      add(
          new Transition(
              MessageCodec.value(Track.values(), in.readUnsignedByte()),
              MessageCodec.value(Span.values(), in.readUnsignedByte()),
              MessageCodec.finite(in),
              MessageCodec.finite(in),
              MessageCodec.finite(in),
              MessageCodec.finite(in),
              in.readInt(),
              in.readInt(),
              MessageCodec.value(Easing.values(), in.readUnsignedByte()),
              in.readBoolean()));
    }
    count = in.readUnsignedShort();
    for (int i = 0; i < count; i++) {
      wave(
          MessageCodec.value(Track.values(), in.readUnsignedByte()),
          MessageCodec.finite(in),
          MessageCodec.finite(in),
          MessageCodec.finite(in),
          in.readFloat());
    }
  }
}
