package dev.xlays.vexel.module;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Named configuration profiles stored as {@code <dir>/profiles/<name>.json}. The active profile
 * name is remembered in {@code <dir>/active.txt}. Import and export use plain JSON text.
 */
public final class ProfileManager {
    public static final String DEFAULT = "default";
    private static final Pattern VALID = Pattern.compile("[A-Za-z0-9_-]{1,32}");
    private static final int MAX_IMPORT_CHARS = 1_000_000;

    private final Path dir;
    private final Collection<? extends Configurable> modules;
    private final Collection<? extends Configurable> hud;
    private String active = DEFAULT;

    public ProfileManager(Path dir, Collection<? extends Configurable> modules,
                          Collection<? extends Configurable> hud) {
        this.dir = dir;
        this.modules = modules;
        this.hud = hud;
    }

    public static boolean isValidName(String name) {
        return name != null && VALID.matcher(name).matches();
    }

    private Path file(String name) {
        return dir.resolve("profiles").resolve(name.toLowerCase(Locale.ROOT) + ".json");
    }

    public String active() {
        return active;
    }

    /** Reads which profile was last used. Falls back to "default" if the note is missing or invalid. */
    public void readActive() {
        try {
            Path note = dir.resolve("active.txt");
            if (Files.isRegularFile(note)) {
                String name = Files.readString(note, StandardCharsets.UTF_8).trim();
                if (isValidName(name)) {
                    active = name.toLowerCase(Locale.ROOT);
                }
            }
        } catch (IOException ignored) {
            active = DEFAULT;
        }
    }

    private void writeActive() throws IOException {
        Files.createDirectories(dir);
        Files.writeString(dir.resolve("active.txt"), active, StandardCharsets.UTF_8);
    }

    public List<String> list() {
        List<String> names = new ArrayList<>();
        Path profiles = dir.resolve("profiles");
        if (Files.isDirectory(profiles)) {
            try (Stream<Path> files = Files.list(profiles)) {
                files.map(p -> p.getFileName().toString())
                        .filter(n -> n.endsWith(".json"))
                        .map(n -> n.substring(0, n.length() - 5))
                        .filter(ProfileManager::isValidName)
                        .sorted()
                        .forEach(names::add);
            } catch (IOException ignored) {
                // an unreadable folder just means no profiles are listed
            }
        }
        return names;
    }

    /** Saves the current state under the active profile name. */
    public void saveActive() throws IOException {
        save(active);
    }

    public void save(String name) throws IOException {
        requireValid(name);
        ConfigStore.save(file(name), modules, hud);
        active = name.toLowerCase(Locale.ROOT);
        writeActive();
    }

    /** Loads a profile and makes it the active one. */
    public ConfigStore.Result load(String name) throws IOException {
        requireValid(name);
        ConfigStore.Result result = ConfigStore.load(file(name), modules, hud);
        if (result == ConfigStore.Result.LOADED || result == ConfigStore.Result.RESTORED_FROM_BACKUP) {
            active = name.toLowerCase(Locale.ROOT);
            writeActive();
        }
        return result;
    }

    public boolean delete(String name) throws IOException {
        requireValid(name);
        Path f = file(name);
        Files.deleteIfExists(f.resolveSibling(f.getFileName() + ".bak"));
        return Files.deleteIfExists(f);
    }

    /** JSON text of the current state, for the clipboard or a file. */
    public String exportCurrent() {
        return ConfigStore.toJson(modules, hud);
    }

    /** Parses JSON text and, only if it is valid, saves it as a profile and applies it. */
    public void importAs(String name, String json) throws IOException, Json.JsonException {
        requireValid(name);
        if (json == null || json.length() > MAX_IMPORT_CHARS) {
            throw new Json.JsonException("import text is missing or too large");
        }
        Json.parse(json);
        ConfigStore.applyJson(json, modules, hud);
        save(name);
    }

    private static void requireValid(String name) {
        if (!isValidName(name)) {
            throw new IllegalArgumentException("profile names use letters, digits, - and _ (max 32)");
        }
    }
}
