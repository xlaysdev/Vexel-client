package dev.xlays.vexel.module;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

public final class ModuleManager {
    private final List<Module> modules = new ArrayList<>();

    public void register(Module module) {
        Objects.requireNonNull(module, "module");
        if (find(module.name()).isPresent()) {
            throw new IllegalArgumentException("duplicate module name: " + module.name());
        }
        modules.add(module);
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

    /**
     * Applies a key press or release to every module bound to that key.
     *
     * @return true if at least one module reacted
     */
    public boolean handleKey(int keyCode, boolean pressed) {
        if (keyCode == Module.NO_KEY) {
            return false;
        }
        boolean handled = false;
        for (Module module : modules) {
            if (module.keyCode() != keyCode) {
                continue;
            }
            if (module.holdToActivate()) {
                module.setEnabled(pressed);
                handled = true;
            } else if (pressed) {
                module.toggle();
                handled = true;
            }
        }
        return handled;
    }
}
