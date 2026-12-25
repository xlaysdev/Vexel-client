package dev.xlays.vexel.module;

import java.util.Locale;

/** Readable names for GLFW key codes (letters, digits, function keys and the common specials). */
public final class KeyNames {
    public static final int KEY_ESCAPE = 256;
    public static final int KEY_BACKSPACE = 259;
    public static final int KEY_DELETE = 261;

    private KeyNames() {
    }

    /**
     * Whether pressing {@code pressed} should toggle a module bound to {@code bound}. Unbound (-1) never
     * fires, and neither does an unknown key (-1, reported by some media or Fn keys), even though both are -1.
     */
    public static boolean fires(int bound, int pressed) {
        return bound >= 0 && pressed >= 0 && bound == pressed && !isReserved(pressed);
    }

    /** Keys that cannot be bound: Esc, F3 (Minecraft's debug key) and Right Shift (opens the menu). */
    public static boolean isReserved(int key) {
        return key == KEY_ESCAPE || key == 292 || key == 344;
    }

    public static String name(int key) {
        if (key < 0) {
            return "None";
        }
        if (key >= 65 && key <= 90) {
            return String.valueOf((char) key);
        }
        if (key >= 48 && key <= 57) {
            return String.valueOf((char) key);
        }
        if (key >= 290 && key <= 314) {
            return "F" + (key - 289);
        }
        if (key >= 320 && key <= 329) {
            return "Num " + (key - 320);
        }
        return switch (key) {
            case 32 -> "Space";
            case 39 -> "'";
            case 44 -> ",";
            case 45 -> "-";
            case 46 -> ".";
            case 47 -> "/";
            case 59 -> ";";
            case 61 -> "=";
            case 91 -> "[";
            case 92 -> "\\";
            case 93 -> "]";
            case 96 -> "`";
            case 256 -> "Esc";
            case 257 -> "Enter";
            case 258 -> "Tab";
            case 259 -> "Backspace";
            case 260 -> "Insert";
            case 261 -> "Delete";
            case 262 -> "Right";
            case 263 -> "Left";
            case 264 -> "Down";
            case 265 -> "Up";
            case 266 -> "Page Up";
            case 267 -> "Page Down";
            case 268 -> "Home";
            case 269 -> "End";
            case 280 -> "Caps Lock";
            case 340 -> "L Shift";
            case 341 -> "L Ctrl";
            case 342 -> "L Alt";
            case 344 -> "R Shift";
            case 345 -> "R Ctrl";
            case 346 -> "R Alt";
            default -> "Key " + key;
        };
    }

    /** Case-insensitive check used by search-style matching of key names. */
    public static boolean matches(int key, String text) {
        return name(key).toLowerCase(Locale.ROOT).contains(text.toLowerCase(Locale.ROOT));
    }
}
