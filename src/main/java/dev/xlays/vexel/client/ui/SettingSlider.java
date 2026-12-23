package dev.xlays.vexel.client.ui;

import dev.xlays.vexel.module.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.network.chat.Component;

/** Slider for a {@link NumberSetting}. */
public final class SettingSlider extends AbstractSliderButton {
    private final NumberSetting setting;

    public SettingSlider(int x, int y, int width, int height, NumberSetting setting) {
        super(x, y, width, height, Component.empty(), setting.fraction());
        this.setting = setting;
        updateMessage();
    }

    @Override
    protected void updateMessage() {
        setMessage(Component.literal(setting.name() + ": " + setting.display()));
    }

    @Override
    protected void applyValue() {
        setting.setFraction(value);
    }

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int x = getX();
        int y = getY();
        int w = getWidth();
        int h = getHeight();
        boolean hover = mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
        graphics.fill(x, y, x + w, y + h, hover ? Theme.WIDGET_HOVER : Theme.WIDGET);
        int filled = (int) Math.round((w - 2) * Math.max(0.0, Math.min(1.0, value)));
        graphics.fill(x + 1, y + h - 4, x + 1 + filled, y + h - 1, Theme.ACCENT);
        Font font = Minecraft.getInstance().font;
        String label = font.plainSubstrByWidth(getMessage().getString(), Math.max(0, w - 8));
        graphics.drawString(font, label, x + 5, y + (h - font.lineHeight) / 2 - 1, Theme.TEXT, false);
    }
}
