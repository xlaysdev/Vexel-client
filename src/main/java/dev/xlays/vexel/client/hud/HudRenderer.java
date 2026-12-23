package dev.xlays.vexel.client.hud;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Draws every enabled HUD element, stacking lines per screen corner. The text of each element is
 * rebuilt about ten times a second instead of every frame; drawing it still happens every frame.
 */
public final class HudRenderer {
    private static final int MARGIN = 4;
    private static final int COLOR = 0xFFFFFFFF;
    private static final long REFRESH_MS = 100;

    private static final Map<HudElement, List<String>> CACHE = new IdentityHashMap<>();
    private static long lastRefresh;

    private HudRenderer() {
    }

    public static void render(GuiGraphics graphics, Minecraft mc, List<HudElement> elements) {
        long now = System.currentTimeMillis();
        if (now - lastRefresh >= REFRESH_MS) {
            lastRefresh = now;
            CACHE.clear();
            for (HudElement element : elements) {
                if (element.isEnabled()) {
                    CACHE.put(element, List.copyOf(element.lines(mc)));
                }
            }
        }

        Map<HudElement.Anchor, List<String>> byAnchor = new EnumMap<>(HudElement.Anchor.class);
        for (HudElement element : elements) {
            if (!element.isEnabled()) {
                continue;
            }
            List<String> lines = CACHE.get(element);
            if (lines != null && !lines.isEmpty()) {
                byAnchor.computeIfAbsent(element.anchor(), a -> new ArrayList<>()).addAll(lines);
            }
        }

        Font font = mc.font;
        int width = mc.getWindow().getGuiScaledWidth();
        int height = mc.getWindow().getGuiScaledHeight();
        int step = font.lineHeight + 1;

        for (Map.Entry<HudElement.Anchor, List<String>> entry : byAnchor.entrySet()) {
            List<String> lines = entry.getValue();
            boolean bottom = entry.getKey() == HudElement.Anchor.BOTTOM_LEFT
                    || entry.getKey() == HudElement.Anchor.BOTTOM_RIGHT;
            boolean right = entry.getKey() == HudElement.Anchor.TOP_RIGHT
                    || entry.getKey() == HudElement.Anchor.BOTTOM_RIGHT;
            int y = bottom ? height - MARGIN - step * lines.size() + 1 : MARGIN;
            for (String line : lines) {
                int x = right ? width - MARGIN - font.width(line) : MARGIN;
                graphics.drawString(font, line, x, y, COLOR, true);
                y += step;
            }
        }

        for (HudElement element : elements) {
            if (element.isEnabled()) {
                element.draw(graphics, mc, width, height);
            }
        }
    }
}
