package dev.xlays.vexel.module;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Properties;

/** Saves and loads module state (enabled, key, settings) as a properties file. */
public final class ConfigStore {
    private ConfigStore() {
    }

    /** Stable key prefix for a module: lowercase, non-alphanumerics replaced by underscores. */
    static String id(String text) {
        return text.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_");
    }

    public static void save(ModuleManager manager, Path file) throws IOException {
        Properties props = new Properties();
        for (Module module : manager.modules()) {
            String base = id(module.name());
            if (!module.holdToActivate()) {
                props.setProperty(base + ".enabled", Boolean.toString(module.isEnabled()));
            }
            props.setProperty(base + ".key", Integer.toString(module.keyCode()));
            for (Setting setting : module.settings()) {
                props.setProperty(base + ".setting." + id(setting.name()), setting.serialize());
            }
        }
        Path parent = file.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Path temp = file.resolveSibling(file.getFileName() + ".tmp");
        try (OutputStream out = Files.newOutputStream(temp)) {
            props.store(out, "Vexel module configuration");
        }
        try {
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    /** Loads values for modules that exist. Missing files, unknown keys and bad values are ignored. */
    public static void load(ModuleManager manager, Path file) throws IOException {
        if (!Files.isRegularFile(file)) {
            return;
        }
        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(file)) {
            props.load(in);
        }
        for (Module module : manager.modules()) {
            String base = id(module.name());
            for (Setting setting : module.settings()) {
                String raw = props.getProperty(base + ".setting." + id(setting.name()));
                if (raw != null) {
                    setting.load(raw);
                }
            }
            String key = props.getProperty(base + ".key");
            if (key != null) {
                try {
                    module.setKeyCode(Integer.parseInt(key.trim()));
                } catch (NumberFormatException ignored) {
                    // keep the default key
                }
            }
            String enabled = props.getProperty(base + ".enabled");
            if (enabled != null && !module.holdToActivate()) {
                module.setEnabled(Boolean.parseBoolean(enabled.trim()));
            }
        }
    }
}
