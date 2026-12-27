package dev.xlays.vexel.client.ui;

import dev.xlays.vexel.client.hud.HudElement;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * Drag HUD elements where you want them. The real HUD is drawn behind this screen, so what you
 * see is what you get. Right click an element to put it back, "Reset all" restores every position.
 */
public final class HudEditorScreen extends Screen {
    private final List<HudElement> elements;
    private final Screen parent;
    private final Runnable onDone;
    private HudElement dragging;
    private double grabX;
    private double grabY;
    private int startOffsetX;
    private int startOffsetY;
    private int resetX;
    private int resetY;
    private int doneX;
    private int buttonY;

    public HudEditorScreen(List<HudElement> elements, Screen parent, Runnable onDone) {
        super(Component.literal("HUD Editor"));
        this.elements = elements;
        this.parent = parent;
        this.onDone = onDone;
    }

    private HudElement elementAt(double mx, double my) {
        HudElement found = null;
        for (HudElement element : elements) {
            if (element.isEnabled() && element.isPlaced()
                    && mx >= element.boundsX() - 2 && mx <= element.boundsX() + element.boundsW() + 2
                    && my >= element.boundsY() - 2 && my <= element.boundsY() + element.boundsH() + 2) {
                found = element;
            }
        }
        return found;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, 0x44000000);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        HudElement hover = dragging != null ? dragging : elementAt(mouseX, mouseY);
        for (HudElement element : elements) {
            if (!element.isEnabled() || !element.isPlaced()) {
                continue;
            }
            int x0 = element.boundsX() - 2;
            int y0 = element.boundsY() - 2;
            int x1 = element.boundsX() + element.boundsW() + 2;
            int y1 = element.boundsY() + element.boundsH() + 2;
            int color = element == hover ? 0xFF55FFFF : 0x88FFFFFF;
            graphics.fill(x0, y0, x1, y0 + 1, color);
            graphics.fill(x0, y1 - 1, x1, y1, color);
            graphics.fill(x0, y0, x0 + 1, y1, color);
            graphics.fill(x1 - 1, y0, x1, y1, color);
            if (element == hover) {
                graphics.drawString(font, element.name(), x0, Math.max(0, y0 - 10), 0xFF55FFFF, true);
            }
        }
        String hint = "Drag elements to move them  |  Right click: reset one  |  Esc: back";
        graphics.drawCenteredString(font, hint, width / 2, height / 2 - 30, 0xFFFFFFFF);

        buttonY = height / 2 - 12;
        int bw = 90;
        resetX = width / 2 - bw - 4;
        doneX = width / 2 + 4;
        button(graphics, resetX, buttonY, bw, "Reset all", mouseX, mouseY);
        button(graphics, doneX, buttonY, bw, "Done", mouseX, mouseY);
    }

    private void button(GuiGraphics graphics, int x, int y, int w, String label, int mx, int my) {
        boolean hot = mx >= x && mx < x + w && my >= y && my < y + 18;
        graphics.fill(x, y, x + w, y + 18, hot ? 0xFF2A2A34 : 0xFF1C1C22);
        graphics.drawCenteredString(font, label, x + w / 2, y + 5, 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x();
        double my = event.y();
        if (event.button() == 0 && my >= buttonY && my < buttonY + 18) {
            if (mx >= resetX && mx < resetX + 90) {
                for (HudElement element : elements) {
                    element.setOffset(0, 0);
                }
                return true;
            }
            if (mx >= doneX && mx < doneX + 90) {
                onClose();
                return true;
            }
        }
        HudElement target = elementAt(mx, my);
        if (target == null) {
            return super.mouseClicked(event, doubleClick);
        }
        if (event.button() == 1) {
            target.setOffset(0, 0);
            return true;
        }
        if (event.button() == 0) {
            dragging = target;
            grabX = mx;
            grabY = my;
            startOffsetX = target.offsetX();
            startOffsetY = target.offsetY();
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (dragging == null) {
            return super.mouseDragged(event, dx, dy);
        }
        dragging.setOffset(startOffsetX + (int) Math.round(event.x() - grabX),
                startOffsetY + (int) Math.round(event.y() - grabY));
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragging = null;
        return super.mouseReleased(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == 256) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        onDone.run();
        Minecraft.getInstance().setScreen(parent);
    }
}
