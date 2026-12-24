package dev.xlays.vexel.module;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/** One feature of the client: a name, an on/off state and settings. Toggled from the menu; a key can optionally be bound (none by default). */
public abstract class Module implements Configurable {
    private final String name;
    private final String description;
    private final Category category;
    private final List<Setting> settings = new ArrayList<>();
    private Consumer<Module> toggleListener = m -> { };
    private boolean enabled;
    private int keybind = -1;

    protected Module(String name, String description, Category category, boolean enabledByDefault) {
        this.name = Objects.requireNonNull(name, "name");
        this.description = Objects.requireNonNull(description, "description");
        this.category = Objects.requireNonNull(category, "category");
        this.enabled = enabledByDefault;
    }

    @Override
    public final String name() {
        return name;
    }

    public final String description() {
        return description;
    }

    public final Category category() {
        return category;
    }

    @Override
    public final boolean isEnabled() {
        return enabled;
    }

    @Override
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
        toggleListener.accept(this);
    }

    @Override
    public final int keybind() {
        return keybind;
    }

    @Override
    public final void setKeybind(int key) {
        keybind = key < 0 ? -1 : key;
    }

    public final void toggle() {
        setEnabled(!enabled);
    }

    @Override
    public final List<Setting> settings() {
        return Collections.unmodifiableList(settings);
    }

    final void setToggleListener(Consumer<Module> listener) {
        this.toggleListener = Objects.requireNonNull(listener, "listener");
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
