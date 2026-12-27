package dev.xlays.vexel.module;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/** Window position, size and last tab of the menu. Always usable: bad files fall back to defaults. */
public final class GuiState {
    public static final int MIN_WIDTH = 380;
    public static final int MIN_HEIGHT = 230;

    public int x = -1;
    public int y = -1;
    public int width = 520;
    public int height = 290;
    public String tab = "";

    /** Keeps the window at least partly on screen and within sane sizes. Call before drawing. */
    public void clamp(int screenWidth, int screenHeight) {
        width = Math.max(MIN_WIDTH, Math.min(width, Math.max(MIN_WIDTH, screenWidth - 8)));
        height = Math.max(MIN_HEIGHT, Math.min(height, Math.max(MIN_HEIGHT, screenHeight - 8)));
        if (x < 0 || y < 0) {
            x = (screenWidth - width) / 2;
            y = (screenHeight - height) / 2;
        }
        x = Math.max(0, Math.min(x, Math.max(0, screenWidth - width)));
        y = Math.max(0, Math.min(y, Math.max(0, screenHeight - height)));
    }

    public void save(Path file) throws IOException {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("x", (double) x);
        map.put("y", (double) y);
        map.put("width", (double) width);
        map.put("height", (double) height);
        map.put("tab", tab);
        ConfigStore.writeAtomically(file, Json.write(map));
    }

    public static GuiState load(Path file) {
        GuiState state = new GuiState();
        try {
            if (!Files.isRegularFile(file)) {
                return state;
            }
            Object root = Json.parse(Files.readString(file, StandardCharsets.UTF_8));
            if (root instanceof Map<?, ?> map) {
                state.x = intOf(map.get("x"), state.x);
                state.y = intOf(map.get("y"), state.y);
                state.width = intOf(map.get("width"), state.width);
                state.height = intOf(map.get("height"), state.height);
                if (map.get("tab") instanceof String tab && tab.length() <= 32) {
                    state.tab = tab;
                }
            }
        } catch (IOException | Json.JsonException e) {
            return new GuiState();
        }
        return state;
    }

    private static int intOf(Object value, int fallback) {
        if (value instanceof Number n && Double.isFinite(n.doubleValue())
                && Math.abs(n.doubleValue()) < 100000) {
            return (int) n.doubleValue();
        }
        return fallback;
    }
}
