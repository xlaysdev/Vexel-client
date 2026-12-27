package dev.xlays.vexel.module;

import java.util.Objects;

/** A short piece of text, for example a comma-separated list of block ids. */
public final class TextSetting implements Setting {
    private static final int MAX_LENGTH = 800;

    private final String name;
    private String value;

    public TextSetting(String name, String defaultValue) {
        this.name = Objects.requireNonNull(name, "name");
        this.value = limit(Objects.requireNonNull(defaultValue, "defaultValue"));
    }

    @Override
    public String name() {
        return name;
    }

    public String get() {
        return value;
    }

    public void set(String newValue) {
        if (newValue != null) {
            value = limit(newValue);
        }
    }

    private static String limit(String text) {
        return text.length() > MAX_LENGTH ? text.substring(0, MAX_LENGTH) : text;
    }

    @Override
    public String serialize() {
        return value;
    }

    @Override
    public void load(String raw) {
        set(raw);
    }
}
