package dev.xdpxi.xdlib.api.v7.message;

import dev.xdpxi.xdlib.api.v7.gui.GuiId;

/** Sound played while a typewriter message appears. */
public enum TypingSound {
  NONE(null),
  /** A low voice blip. */
  LOW("xdlib:typing_low"),
  /** A shorter low voice blip. */
  LOW_SHORT("xdlib:typing_low_short");

  private final GuiId id;

  TypingSound(String id) {
    this.id = id == null ? null : GuiId.of(id);
  }

  /** Sound event id, {@code null} for {@link #NONE}. */
  public GuiId id() {
    return id;
  }
}
