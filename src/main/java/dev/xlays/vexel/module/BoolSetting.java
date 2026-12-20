package dev.xlays.vexel.module;

import java.util.Objects;

public final class BoolSetting implements Setting {
    private final String name;
    private boolean value;

    public BoolSetting(String name, boolean defaultValue) {
        this.name = Objects.requireNonNull(name, "name");
        this.value = defaultValue;
    }

    @Override
    public String name() {
        return name;
    }

    public boolean get() {
        return value;
    }

    public void set(boolean value) {
        this.value = value;
    }

    @Override
    public String serialize() {
        return Boolean.toString(value);
    }

    @Override
    public void load(String raw) {
        if ("true".equalsIgnoreCase(raw)) {
            value = true;
        } else if ("false".equalsIgnoreCase(raw)) {
            value = false;
        }
    }
}
