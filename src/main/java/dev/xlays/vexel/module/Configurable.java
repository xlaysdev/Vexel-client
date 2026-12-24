package dev.xlays.vexel.module;

import java.util.List;

/** Anything with a name, an on/off state and settings that is saved to the config file. */
public interface Configurable {
    String name();

    boolean isEnabled();

    void setEnabled(boolean enabled);

    List<Setting> settings();

    /** GLFW key code that toggles this item, or -1 for none. Only modules use it. */
    default int keybind() {
        return -1;
    }

    default void setKeybind(int key) {
    }
}
