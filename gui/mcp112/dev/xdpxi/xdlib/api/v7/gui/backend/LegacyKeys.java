package dev.xdpxi.xdlib.api.v7.gui.backend;

import org.lwjgl.input.Keyboard;

/**
 * Converts LWJGL 2 key codes to the GLFW key codes that the GUI API uses. Minecraft before 1.13 uses
 * LWJGL 2. Keys that have no entry map to {@code -1}.
 */
final class LegacyKeys {
  private LegacyKeys() {}

  /** GLFW modifier bits: shift 1, control 2, alt 4, super 8. */
  static int modifiers() {
    int mods = 0;
    if (Keyboard.isKeyDown(Keyboard.KEY_LSHIFT) || Keyboard.isKeyDown(Keyboard.KEY_RSHIFT)) {
      mods |= 1;
    }
    if (Keyboard.isKeyDown(Keyboard.KEY_LCONTROL) || Keyboard.isKeyDown(Keyboard.KEY_RCONTROL)) {
      mods |= 2;
    }
    if (Keyboard.isKeyDown(Keyboard.KEY_LMENU) || Keyboard.isKeyDown(Keyboard.KEY_RMENU)) {
      mods |= 4;
    }
    return mods;
  }

  private static final String LETTER_ROW_1 = "QWERTYUIOP";
  private static final String LETTER_ROW_2 = "ASDFGHJKL";
  private static final String LETTER_ROW_3 = "ZXCVBNM";

  static int toGlfw(int key) {
    // Letters: LWJGL 2 numbers them by keyboard row. GLFW uses the ASCII upper case letter.
    if (key >= Keyboard.KEY_Q && key <= Keyboard.KEY_P) {
      return LETTER_ROW_1.charAt(key - Keyboard.KEY_Q);
    }
    if (key >= Keyboard.KEY_A && key <= Keyboard.KEY_L) {
      return LETTER_ROW_2.charAt(key - Keyboard.KEY_A);
    }
    if (key >= Keyboard.KEY_Z && key <= Keyboard.KEY_M) {
      return LETTER_ROW_3.charAt(key - Keyboard.KEY_Z);
    }
    // Digits: KEY_1 to KEY_9 are 2 to 10, KEY_0 is 11. GLFW uses ASCII digits.
    if (key >= Keyboard.KEY_1 && key <= Keyboard.KEY_9) {
      return '1' + (key - Keyboard.KEY_1);
    }
    if (key == Keyboard.KEY_0) {
      return '0';
    }
    // Function keys: GLFW F1 is 290.
    if (key >= Keyboard.KEY_F1 && key <= Keyboard.KEY_F10) {
      return 290 + (key - Keyboard.KEY_F1);
    }
    if (key == Keyboard.KEY_F11) return 300;
    if (key == Keyboard.KEY_F12) return 301;
    switch (key) {
      case Keyboard.KEY_ESCAPE:
        return 256;
      case Keyboard.KEY_RETURN:
        return 257;
      case Keyboard.KEY_TAB:
        return 258;
      case Keyboard.KEY_BACK:
        return 259;
      case Keyboard.KEY_INSERT:
        return 260;
      case Keyboard.KEY_DELETE:
        return 261;
      case Keyboard.KEY_RIGHT:
        return 262;
      case Keyboard.KEY_LEFT:
        return 263;
      case Keyboard.KEY_DOWN:
        return 264;
      case Keyboard.KEY_UP:
        return 265;
      case Keyboard.KEY_PRIOR:
        return 266;
      case Keyboard.KEY_NEXT:
        return 267;
      case Keyboard.KEY_HOME:
        return 268;
      case Keyboard.KEY_END:
        return 269;
      case Keyboard.KEY_SPACE:
        return 32;
      case Keyboard.KEY_NUMPADENTER:
        return 335;
      case Keyboard.KEY_LSHIFT:
        return 340;
      case Keyboard.KEY_LCONTROL:
        return 341;
      case Keyboard.KEY_LMENU:
        return 342;
      case Keyboard.KEY_RSHIFT:
        return 344;
      case Keyboard.KEY_RCONTROL:
        return 345;
      case Keyboard.KEY_RMENU:
        return 346;
      case Keyboard.KEY_MINUS:
        return 45;
      case Keyboard.KEY_EQUALS:
        return 61;
      case Keyboard.KEY_COMMA:
        return 44;
      case Keyboard.KEY_PERIOD:
        return 46;
      case Keyboard.KEY_SLASH:
        return 47;
      case Keyboard.KEY_SEMICOLON:
        return 59;
      case Keyboard.KEY_APOSTROPHE:
        return 39;
      case Keyboard.KEY_LBRACKET:
        return 91;
      case Keyboard.KEY_RBRACKET:
        return 93;
      case Keyboard.KEY_BACKSLASH:
        return 92;
      default:
        return -1;
    }
  }
}
