package dev.xlays.vexel.module;

/** A named, persistable value that belongs to a module. */
public interface Setting {
    String name();

    /** Text form written to the config file. */
    String serialize();

    /**
     * Restores the value from its text form. Invalid input is ignored and the
     * current value is kept.
     */
    void load(String raw);
}
