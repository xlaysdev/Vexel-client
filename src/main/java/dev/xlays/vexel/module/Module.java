package dev.xlays.vexel.module;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** One feature of the client: a name, an on/off state, an optional key and settings. */
public abstract class Module {
    public static final int NO_KEY = -1;

    private final String name;
    private final String description;
    private final Category category;
    private final boolean holdToActivate;
    private final List<Setting> settings = new ArrayList<>();
    private boolean enabled;
    private int keyCode = NO_KEY;

    protected Module(String name, String description, Category category,
                     boolean enabledByDefault, boolean holdToActivate) {
        this.name = Objects.requireNonNull(name, "name");
        this.description = Objects.requireNonNull(description, "description");
        this.category = Objects.requireNonNull(category, "category");
        this.enabled = enabledByDefault;
        this.holdToActivate = holdToActivate;
    }

    public final String name() {
        return name;
    }

    public final String description() {
        return description;
    }

    public final Category category() {
        return category;
    }

    /** When true the module is on only while its key is held down. */
    public final boolean holdToActivate() {
        return holdToActivate;
    }

    public final boolean isEnabled() {
        return enabled;
    }

    public final void setEnabled(boolean value) {
        if (value == enabled) {
            return;
        }
        enabled = value;
        if (value) {
            onEnable();
        } else {
            onDisable();
        }
    }

    public final void toggle() {
        setEnabled(!enabled);
    }

    public final int keyCode() {
        return keyCode;
    }

    public final void setKeyCode(int keyCode) {
        this.keyCode = keyCode < 0 ? NO_KEY : keyCode;
    }

    public final List<Setting> settings() {
        return Collections.unmodifiableList(settings);
    }

    protected final <S extends Setting> S add(S setting) {
        settings.add(Objects.requireNonNull(setting, "setting"));
        return setting;
    }

    protected void onEnable() {
    }

    protected void onDisable() {
    }
}
