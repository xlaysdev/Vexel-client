package dev.xlays.vexel.module;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

public final class ModuleManager {
    private final List<Module> modules = new ArrayList<>();
    private final List<Consumer<Module>> toggleListeners = new ArrayList<>();

    public void register(Module module) {
        Objects.requireNonNull(module, "module");
        if (find(module.name()).isPresent()) {
            throw new IllegalArgumentException("duplicate module name: " + module.name());
        }
        module.setToggleListener(this::fireToggled);
        modules.add(module);
    }

    /** Called after any registered module is switched on or off. */
    public void addToggleListener(Consumer<Module> listener) {
        toggleListeners.add(Objects.requireNonNull(listener, "listener"));
    }

    private void fireToggled(Module module) {
        for (Consumer<Module> listener : toggleListeners) {
            listener.accept(module);
        }
    }

    public List<Module> modules() {
        return Collections.unmodifiableList(modules);
    }

    public List<Module> modules(Category category) {
        return modules.stream().filter(m -> m.category() == category).toList();
    }

    public Optional<Module> find(String name) {
        String wanted = name.toLowerCase(Locale.ROOT);
        return modules.stream().filter(m -> m.name().toLowerCase(Locale.ROOT).equals(wanted)).findFirst();
    }
}
