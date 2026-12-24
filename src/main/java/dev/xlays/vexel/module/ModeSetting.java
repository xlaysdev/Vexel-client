package dev.xlays.vexel.module;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

/** One choice out of a fixed list (shown as a dropdown). Unknown saved values are ignored. */
public final class ModeSetting implements Setting {
    private final String name;
    private final List<String> options;
    private int index;

    public ModeSetting(String name, String defaultOption, String... options) {
        this.name = Objects.requireNonNull(name, "name");
        if (options.length == 0) {
            throw new IllegalArgumentException("at least one option required");
        }
        this.options = List.of(options);
        int found = this.options.indexOf(defaultOption);
        if (found < 0) {
            throw new IllegalArgumentException("default is not one of the options: " + defaultOption);
        }
        this.index = found;
    }

    @Override
    public String name() {
        return name;
    }

    public List<String> options() {
        return options;
    }

    public int index() {
        return index;
    }

    public String get() {
        return options.get(index);
    }

    public boolean is(String option) {
        return get().equals(option);
    }

    public void setIndex(int newIndex) {
        if (newIndex >= 0 && newIndex < options.size()) {
            index = newIndex;
        }
    }

    public void cycle(int step) {
        int n = options.size();
        index = ((index + step) % n + n) % n;
    }

    @Override
    public String serialize() {
        return get();
    }

    @Override
    public void load(String raw) {
        if (raw == null) {
            return;
        }
        String wanted = raw.trim().toLowerCase(Locale.ROOT);
        for (int i = 0; i < options.size(); i++) {
            if (options.get(i).toLowerCase(Locale.ROOT).equals(wanted)) {
                index = i;
                return;
            }
        }
    }
}
