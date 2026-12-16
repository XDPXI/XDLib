package dev.xdpxi.xdlib.api.v7.dimension;

import java.util.List;

/** Shared state of {@link Dimension.Builder}. Not part of the public API. */
abstract class DimensionBuilder {
  final Dimension d = new Dimension();

  DimensionBuilder(String id) {
    DimensionId.of(id); // validates early
    d.id = id;
  }

  /** Normalizes, validates and returns a deep copy of {@code in}. */
  static Dimension finish(Dimension in, List<String> decodeWarnings) {
    Dimension.Report r = DimensionValidator.validate(in);
    if (!r.ok()) {
      throw new DimensionException(
          "Invalid dimension '" + in.id + "':\n  - " + String.join("\n  - ", r.errors));
    }
    Dimension out = DimensionValidator.normalize(in);
    return out;
  }
}
