package dev.xlays.vexel.module;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Saves and loads on/off state, keybinds and settings as JSON. Modules and HUD elements live in
 * separate sections. A file that cannot be parsed is moved aside and the previous good copy
 * ({@code .bak}) is tried instead, so a corrupted file never stops the game from starting.
 */
public final class ConfigStore {
    static final int FORMAT_VERSION = 2;

    /** What {@link #load} did. */
    public enum Result { LOADED, RESTORED_FROM_BACKUP, MISSING, CORRUPT }

    private ConfigStore() {
    }

    /** Stable key part: lowercase, non-alphanumerics replaced by underscores. */
    static String id(String text) {
        return text.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_");
    }

    /** The whole configuration as a JSON string (also used for export). */
    public static String toJson(Collection<? extends Configurable> modules, Collection<? extends Configurable> hud) {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("format", (double) FORMAT_VERSION);
        root.put("modules", section(modules));
        root.put("hud", section(hud));
        return Json.write(root);
    }

    private static Map<String, Object> section(Collection<? extends Configurable> items) {
        Map<String, Object> out = new LinkedHashMap<>();
        for (Configurable item : items) {
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("enabled", item.isEnabled());
            if (item.keybind() >= 0) {
                entry.put("key", (double) item.keybind());
            }
            Map<String, Object> settings = new LinkedHashMap<>();
            for (Setting setting : item.settings()) {
                settings.put(id(setting.name()), setting.serialize());
            }
            entry.put("settings", settings);
            out.put(id(item.name()), entry);
        }
        return out;
    }

    /**
     * Applies JSON text to the given items. Unknown keys and bad values are skipped.
     * @throws Json.JsonException if the text is not a JSON object
     */
    public static void applyJson(String json, Collection<? extends Configurable> modules,
                                 Collection<? extends Configurable> hud) throws Json.JsonException {
        Object root = Json.parse(json);
        if (!(root instanceof Map<?, ?> map)) {
            throw new Json.JsonException("config root is not an object");
        }
        apply(map.get("modules"), modules);
        apply(map.get("hud"), hud);
    }

    private static void apply(Object section, Collection<? extends Configurable> items) {
        if (!(section instanceof Map<?, ?> map)) {
            return;
        }
        for (Configurable item : items) {
            if (!(map.get(id(item.name())) instanceof Map<?, ?> entry)) {
                continue;
            }
            if (entry.get("settings") instanceof Map<?, ?> settings) {
                for (Setting setting : item.settings()) {
                    Object raw = settings.get(id(setting.name()));
                    if (raw instanceof String text) {
                        setting.load(text);
                    } else if (raw instanceof Number || raw instanceof Boolean) {
                        setting.load(String.valueOf(raw));
                    }
                }
            }
            if (entry.get("key") instanceof Number key) {
                double k = key.doubleValue();
                if (k >= 0 && k <= 400 && !KeyNames.isReserved((int) k)) {
                    item.setKeybind((int) k);
                }
            }
            if (entry.get("enabled") instanceof Boolean on) {
                item.setEnabled(on);
            }
        }
    }

    public static void save(Path file, Collection<? extends Configurable> modules,
                            Collection<? extends Configurable> hud) throws IOException {
        writeAtomically(file, toJson(modules, hud));
    }

    /** Writes via a temp file; the previous file is kept as {@code .bak} first. */
    static void writeAtomically(Path file, String text) throws IOException {
        Path parent = file.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Path temp = file.resolveSibling(file.getFileName() + ".tmp");
        Files.writeString(temp, text, StandardCharsets.UTF_8);
        if (Files.isRegularFile(file)) {
            Files.copy(file, file.resolveSibling(file.getFileName() + ".bak"), StandardCopyOption.REPLACE_EXISTING);
        }
        try {
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    public static Result load(Path file, Collection<? extends Configurable> modules,
                              Collection<? extends Configurable> hud) throws IOException {
        if (!Files.isRegularFile(file)) {
            return Result.MISSING;
        }
        try {
            applyJson(Files.readString(file, StandardCharsets.UTF_8), modules, hud);
            return Result.LOADED;
        } catch (Json.JsonException | java.nio.charset.CharacterCodingException e) {
            Path aside = file.resolveSibling(file.getFileName() + ".corrupt-" + System.currentTimeMillis());
            Files.move(file, aside, StandardCopyOption.REPLACE_EXISTING);
            Path backup = file.resolveSibling(file.getFileName() + ".bak");
            if (Files.isRegularFile(backup)) {
                try {
                    applyJson(Files.readString(backup, StandardCharsets.UTF_8), modules, hud);
                    Files.copy(backup, file, StandardCopyOption.REPLACE_EXISTING);
                    return Result.RESTORED_FROM_BACKUP;
                } catch (Json.JsonException | java.nio.charset.CharacterCodingException ignored) {
                    // backup is bad as well: fall through
                }
            }
            return Result.CORRUPT;
        }
    }
}
