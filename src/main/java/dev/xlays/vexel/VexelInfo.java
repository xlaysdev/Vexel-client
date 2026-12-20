package dev.xlays.vexel;

import java.util.Objects;

/** Pure helpers with no Minecraft dependency, so they can be unit tested on their own. */
public final class VexelInfo {
    private VexelInfo() {
    }

    /** Builds the one-line banner written to the log at client startup. */
    public static String banner(String name, String version, String minecraftVersion) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(version, "version");
        Objects.requireNonNull(minecraftVersion, "minecraftVersion");
        if (name.isBlank() || version.isBlank() || minecraftVersion.isBlank()) {
            throw new IllegalArgumentException("name, version and minecraftVersion must not be blank");
        }
        return name + " " + version + " (Minecraft " + minecraftVersion + ")";
    }
}
