package dev.xlays.vexel.module;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.Properties;

/** Reads the old vexel.properties format once, so settings survive the move to JSON. */
public final class LegacyConfig {
    private LegacyConfig() {
    }

    public static boolean load(Path file, Collection<? extends Configurable> modules,
                               Collection<? extends Configurable> hud) throws IOException {
        if (!Files.isRegularFile(file)) {
            return false;
        }
        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(file)) {
            props.load(in);
        }
        read(props, "module.", modules);
        read(props, "hud.", hud);
        return true;
    }

    private static void read(Properties props, String section, Collection<? extends Configurable> items) {
        for (Configurable item : items) {
            String base = section + ConfigStore.id(item.name());
            for (Setting setting : item.settings()) {
                String raw = props.getProperty(base + ".setting." + ConfigStore.id(setting.name()));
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
