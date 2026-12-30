package dev.xlays.vexel.module;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/**
 * A set of block ids ({@code minecraft:diamond_ore}), edited in a picker screen. Saved as a
 * comma-separated list, the same text the old Blocks field used, so existing configs still load.
 */
public final class BlockListSetting implements Setting {
    private static final int MAX_ENTRIES = 4000;

    private final String name;
    private final Set<String> ids = new LinkedHashSet<>();
    private int version;

    public BlockListSetting(String name, String defaultCsv) {
        this.name = Objects.requireNonNull(name, "name");
        parseInto(defaultCsv);
    }

    @Override
    public String name() {
        return name;
    }

    /** Changes every time the list changes, so users can cache work cheaply. */
    public int version() {
        return version;
    }

    public int size() {
        return ids.size();
    }

    public Set<String> ids() {
        return Collections.unmodifiableSet(ids);
    }

    public boolean contains(String id) {
        return ids.contains(normalize(id));
    }

    public void set(String id, boolean on) {
        String key = normalize(id);
        if (key.isEmpty()) {
            return;
        }
        boolean changed = on ? (ids.size() < MAX_ENTRIES && ids.add(key)) : ids.remove(key);
        if (changed) {
            version++;
        }
    }

    public void toggle(String id) {
        set(id, !contains(id));
    }

    public void clear() {
        if (!ids.isEmpty()) {
            ids.clear();
            version++;
        }
    }

    static String normalize(String id) {
        String trimmed = id == null ? "" : id.trim().toLowerCase(Locale.ROOT);
        if (trimmed.isEmpty()) {
            return "";
        }
        return trimmed.contains(":") ? trimmed : "minecraft:" + trimmed;
    }

    private void parseInto(String csv) {
        ids.clear();
        if (csv != null) {
            for (String part : csv.split(",")) {
                String key = normalize(part);
                if (!key.isEmpty() && ids.size() < MAX_ENTRIES) {
                    ids.add(key);
                }
            }
        }
    }

    @Override
    public String serialize() {
        return String.join(",", ids);
    }

    @Override
    public void load(String raw) {
        parseInto(raw);
        version++;
    }
}
