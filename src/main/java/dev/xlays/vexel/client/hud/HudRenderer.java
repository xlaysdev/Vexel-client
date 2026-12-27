package dev.xlays.vexel.client.hud;

import dev.xlays.vexel.module.ThemeColors;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Lays out and draws every enabled HUD element. Each screen corner is a stack; an element sits
 * after the previous one and is then moved by its own drag offset. Text and sizes are refreshed
 * about ten times a second; drawing happens every frame without allocating.
 */
public final class HudRenderer {
    private static final int MARGIN = 4;
    private static final int GAP = 3;
    private static final long REFRESH_MS = 100;
    private static final HudElement.Anchor[] ANCHORS = HudElement.Anchor.values();

    private static long lastRefresh;
    private static long lastFrameNanos;

    private HudRenderer() {
    }

    public static void render(GuiGraphics graphics, Minecraft mc, List<HudElement> elements, HudStyle style) {
        long nowMs = System.currentTimeMillis();
        long nowNanos = System.nanoTime();
        float dt = lastFrameNanos == 0 ? 0.016f : Math.min(0.25f, (nowNanos - lastFrameNanos) / 1.0e9f);
        lastFrameNanos = nowNanos;

        HudText.sync(style);
        Font font = mc.font;
        int step = font.lineHeight + 1;
        if (nowMs - lastRefresh >= REFRESH_MS) {
            lastRefresh = nowMs;
            refresh(mc, elements, style, step);
        }

        int width = mc.getWindow().getGuiScaledWidth();
        int height = mc.getWindow().getGuiScaledHeight();
        ThemeColors theme = style.themeColors();
        boolean shadow = style.shadow.get();
        String colorMode = style.textColor.get();
        String backgroundMode = style.background.get();
        int backgroundColor = "Solid".equals(backgroundMode) ? 0xE0101014 : 0x78000000;

        for (HudElement.Anchor anchor : ANCHORS) {
            boolean right = anchor == HudElement.Anchor.TOP_RIGHT || anchor == HudElement.Anchor.BOTTOM_RIGHT;
            boolean bottom = anchor == HudElement.Anchor.BOTTOM_LEFT || anchor == HudElement.Anchor.BOTTOM_RIGHT;
            int cursor = bottom ? height - MARGIN : MARGIN;
            for (HudElement element : elements) {
                if (element.anchor() != anchor || !element.isEnabled()) {
                    continue;
                }
                int w = element.boundsW;
                int h = element.boundsH;
                if (w <= 0 || h <= 0) {
                    element.placed = false;
                    continue;
                }
                int x = right ? width - MARGIN - w : MARGIN;
                int y = bottom ? cursor - h : cursor;
                cursor = bottom ? y - GAP : y + h + GAP;
                x = Math.max(0, Math.min(width - w, x + element.offsetX()));
                y = Math.max(0, Math.min(height - h, y + element.offsetY()));
                element.boundsX = x;
                element.boundsY = y;
                element.placed = true;

                if (element.isBlock()) {
                    element.drawBlock(graphics, mc, style, x, y, dt);
                    continue;
                }
                List<String> lines = element.cachedLines;
                for (int i = 0; i < lines.size() && i < element.cachedWidths.length; i++) {
                    int lw = element.cachedWidths[i];
                    int lx = right ? x + (w - lw) : x;
                    int ly = y + i * step;
                    if (!"None".equals(backgroundMode)) {
                        graphics.fill(lx - 2, ly - 1, lx + lw + 2, ly + font.lineHeight, backgroundColor);
                    }
                    int color = switch (colorMode) {
                        case "White" -> 0xFFFFFFFF;
                        case "Accent" -> theme.accent(nowMs);
                        default -> theme.color(ly / (double) Math.max(1, height * 0.6), nowMs);
                    };
                    HudText.draw(graphics, font, lines.get(i), lx, ly, color, shadow);
                }
            }
        }
    }

    private static void refresh(Minecraft mc, List<HudElement> elements, HudStyle style, int step) {
        Font font = mc.font;
        for (HudElement element : elements) {
            if (!element.isEnabled()) {
                element.boundsW = 0;
                element.boundsH = 0;
                element.placed = false;
                continue;
            }
            if (element.isBlock()) {
                element.boundsW = element.blockWidth(mc, style);
                element.boundsH = element.blockHeight(mc, style);
                continue;
            }
            List<String> lines = element.lines(mc);
            if (lines.isEmpty()) {
                element.cachedLines = List.of();
                element.boundsW = 0;
                element.boundsH = 0;
                continue;
            }
            List<String> copy = List.copyOf(lines);
            int[] widths = new int[copy.size()];
            int max = 0;
            for (int i = 0; i < widths.length; i++) {
                widths[i] = HudText.width(font, copy.get(i));
                max = Math.max(max, widths[i]);
            }
            element.cachedLines = copy;
            element.cachedWidths = widths;
            element.boundsW = max;
            element.boundsH = copy.size() * step - 1;
        }
    }
}
