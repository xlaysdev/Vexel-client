package dev.xlays.vexel.client.hud;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

/**
 * Draws and measures HUD text with the font chosen in {@link HudStyle}. With the default font no
 * objects are created per call; other fonts reuse cached components (cleared when the font changes
 * or the cache grows large).
 */
public final class HudText {
    private static final int MAX_CACHE = 256;
    private static final Map<String, Component> CACHE = new HashMap<>();
    private static String cachedFor = "";
    private static Style style = Style.EMPTY;
    private static boolean plain = true;

    private HudText() {
    }

    /** Call once per frame before drawing so a changed font setting is picked up. */
    public static void sync(HudStyle hudStyle) {
        String mode = hudStyle.font.get();
        String key = mode + "|" + hudStyle.customFont.get();
        if (key.equals(cachedFor)) {
            return;
        }
        cachedFor = key;
        CACHE.clear();
        String id = switch (mode) {
            case "Uniform" -> "minecraft:uniform";
            case "Illager" -> "minecraft:illageralt";
            case "Custom" -> hudStyle.customFont.get().trim();
            default -> "";
        };
        Identifier parsed = id.isEmpty() ? null : Identifier.tryParse(id);
        if (parsed == null) {
            plain = true;
            style = Style.EMPTY;
        } else {
            plain = false;
            style = Style.EMPTY.withFont(new FontDescription.Resource(parsed));
        }
    }

    private static Component component(String text) {
        Component cached = CACHE.get(text);
        if (cached == null) {
            if (CACHE.size() >= MAX_CACHE) {
                CACHE.clear();
            }
            cached = Component.literal(text).withStyle(style);
            CACHE.put(text, cached);
        }
        return cached;
    }

    public static int width(Font font, String text) {
        return plain ? font.width(text) : font.width(component(text));
    }

    public static void draw(GuiGraphics graphics, Font font, String text, int x, int y, int color, boolean shadow) {
        if (plain) {
            graphics.drawString(font, text, x, y, color, shadow);
        } else {
            graphics.drawString(font, component(text), x, y, color, shadow);
        }
    }
}
