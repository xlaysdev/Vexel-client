package dev.xlays.vexel.client.ui;

import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/** A flat, dark button used for tabs, module rows and the page controls. */
public final class FlatButton extends Button {
    public enum Style { TAB, ROW, SMALL }

    private final Style style;
    private final BooleanSupplier state;

    /**
     * @param state on/off state shown by the button (a selected tab, or an enabled module); may be null
     */
    public FlatButton(int x, int y, int width, int height, String label, Style style,
                      BooleanSupplier state, OnPress onPress) {
        super(x, y, width, height, Component.literal(label), onPress, DEFAULT_NARRATION);
        this.style = style;
        this.state = state;
    }

    @Override
    public void renderContents(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int x = getX();
        int y = getY();
        int w = getWidth();
        int h = getHeight();
        boolean hover = active && mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
        boolean on = state != null && state.getAsBoolean();
        Font font = Minecraft.getInstance().font;
        String label = getMessage().getString();

        switch (style) {
            case TAB -> {
                graphics.fill(x, y, x + w, y + h, on ? Theme.WIDGET_ACTIVE : hover ? Theme.WIDGET_HOVER : Theme.TAB_STRIP);
                if (on) {
                    graphics.fill(x, y + h - 2, x + w, y + h, Theme.ACCENT);
                }
                drawCentered(graphics, font, label, x, y, w, h, on ? Theme.TEXT : Theme.TEXT_DIM);
            }
            case ROW -> {
                graphics.fill(x, y, x + w, y + h, hover ? Theme.WIDGET_HOVER : Theme.WIDGET);
                graphics.fill(x, y, x + 2, y + h, on ? Theme.ON : Theme.BORDER);
                String status = on ? "ON" : "OFF";
                int statusWidth = font.width(status);
                String shown = font.plainSubstrByWidth(label, Math.max(0, w - statusWidth - 16));
                int textY = y + (h - font.lineHeight) / 2 + 1;
                graphics.drawString(font, shown, x + 7, textY, Theme.TEXT, false);
                graphics.drawString(font, status, x + w - statusWidth - 6, textY, on ? Theme.ON : Theme.OFF, false);
            }
            case SMALL -> {
                graphics.fill(x, y, x + w, y + h, !active ? Theme.WIDGET_DISABLED : hover ? Theme.WIDGET_HOVER : Theme.WIDGET);
                drawCentered(graphics, font, label, x, y, w, h, active ? Theme.TEXT : Theme.OFF);
            }
        }
    }

    private static void drawCentered(GuiGraphics graphics, Font font, String text, int x, int y, int w, int h, int color) {
        String shown = font.plainSubstrByWidth(text, Math.max(0, w - 4));
        graphics.drawString(font, shown, x + (w - font.width(shown)) / 2, y + (h - font.lineHeight) / 2 + 1, color, false);
    }
}
