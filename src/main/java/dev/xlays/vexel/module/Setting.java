package dev.xlays.vexel.module;

/** A named, persistable value that belongs to a module. */
public interface Setting {
    String name();

    /** Hidden settings are saved but not shown in the menu (for example HUD positions). */
    default boolean hidden() {
        return false;
    }

    /** Text form written to the config file. */
    String serialize();

    /**
     * Restores the value from its text form. Invalid input is ignored and the
     * current value is kept.
     */
    void load(String raw);
}
