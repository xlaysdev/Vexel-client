package dev.xlays.vexel.module;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Collection;
import java.util.Locale;
import java.util.Properties;

/**
 * Saves and loads on/off state and settings as a properties file. Modules and HUD
 * elements live in separate sections ("module." and "hud.").
 */
public final class ConfigStore {
    private static final String MODULE_SECTION = "module.";
    private static final String HUD_SECTION = "hud.";

    private ConfigStore() {
    }

    /** Stable key part: lowercase, non-alphanumerics replaced by underscores. */
    static String id(String text) {
        return text.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_");
    }

    public static void save(Path file, Collection<? extends Configurable> modules,
                            Collection<? extends Configurable> hud) throws IOException {
        Properties props = new Properties();
        write(props, MODULE_SECTION, modules);
        write(props, HUD_SECTION, hud);
        Path parent = file.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Path temp = file.resolveSibling(file.getFileName() + ".tmp");
        try (OutputStream out = Files.newOutputStream(temp)) {
            props.store(out, "Vexel configuration");
        }
        try {
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    /** Missing files, unknown keys and bad values are ignored. */
    public static void load(Path file, Collection<? extends Configurable> modules,
                            Collection<? extends Configurable> hud) throws IOException {
        if (!Files.isRegularFile(file)) {
            return;
        }
        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(file)) {
            props.load(in);
        }
        read(props, MODULE_SECTION, modules);
        read(props, HUD_SECTION, hud);
    }

    private static void write(Properties props, String section, Collection<? extends Configurable> items) {
        for (Configurable item : items) {
            String base = section + id(item.name());
            props.setProperty(base + ".enabled", Boolean.toString(item.isEnabled()));
            for (Setting setting : item.settings()) {
                props.setProperty(base + ".setting." + id(setting.name()), setting.serialize());
            }
        }
    }

    private static void read(Properties props, String section, Collection<? extends Configurable> items) {
        for (Configurable item : items) {
            String base = section + id(item.name());
            for (Setting setting : item.settings()) {
                String raw = props.getProperty(base + ".setting." + id(setting.name()));
                if (raw != null) {
                    setting.load(raw);
                }
            }
            String enabled = props.getProperty(base + ".enabled");
            if (enabled != null) {
                item.setEnabled(Boolean.parseBoolean(enabled.trim()));
            }
        }
    }
}
