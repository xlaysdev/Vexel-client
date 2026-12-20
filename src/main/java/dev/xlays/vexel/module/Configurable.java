package dev.xlays.vexel.module;

import java.util.List;

/** Anything with a name, an on/off state and settings that is saved to the config file. */
public interface Configurable {
    String name();

    boolean isEnabled();

    void setEnabled(boolean enabled);

    List<Setting> settings();
}
