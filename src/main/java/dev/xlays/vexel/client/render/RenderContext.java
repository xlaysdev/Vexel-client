package dev.xlays.vexel.client.render;

import dev.xlays.vexel.module.Projection;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Draws world-space overlays (boxes, lines, labels) as 2D shapes on top of the game view.
 * It projects with the player's first-person view and the field of view the game reported
 * this frame, so it only matches in first person.
 */
public final class RenderContext {
    private static final int MAX_LINE_STEPS = 3000;

    private final GuiGraphics graphics;
    private final Minecraft mc;
    private final Projection projection;
    private final float partialTick;
    private final int width;
    private final int height;

    public RenderContext(GuiGraphics graphics, Minecraft mc, Projection projection, float partialTick,
                         int width, int height) {
        this.graphics = graphics;
        this.mc = mc;
        this.projection = projection;
        this.partialTick = partialTick;
        this.width = width;
        this.height = height;
    }

    public Minecraft mc() {
        return mc;
    }

    public GuiGraphics graphics() {
        return graphics;
    }

    public float partialTick() {
        return partialTick;
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    /** Pixel position of a world point, or null if it is behind the camera. */
    public double[] project(Vec3 point) {
        return projection.project(point.x, point.y, point.z);
    }

    public void line(double x0, double y0, double x1, double y1, int color) {
        double dx = x1 - x0;
        double dy = y1 - y0;
        int steps = (int) Math.min(MAX_LINE_STEPS, Math.ceil(Math.max(Math.abs(dx), Math.abs(dy))));
        if (steps <= 0) {
            dot(x0, y0, color);
            return;
        }
        for (int i = 0; i <= steps; i++) {
            dot(x0 + dx * i / steps, y0 + dy * i / steps, color);
        }
    }

    private void dot(double x, double y, int color) {
        int px = (int) Math.floor(x);
        int py = (int) Math.floor(y);
        if (px < 0 || py < 0 || px >= width || py >= height) {
            return;
        }
        graphics.fill(px, py, px + 1, py + 1, color);
    }

    public void rect(int x0, int y0, int x1, int y1, int color) {
        graphics.fill(x0, y0, x1, y0 + 1, color);
        graphics.fill(x0, y1 - 1, x1, y1, color);
        graphics.fill(x0, y0, x0 + 1, y1, color);
        graphics.fill(x1 - 1, y0, x1, y1, color);
    }

    /** Outline of the screen-space bounds of a world box. Skipped if any corner is behind the camera. */
    public void box(AABB b, int color) {
        double minX = Double.MAX_VALUE;
        double minY = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE;
        double maxY = -Double.MAX_VALUE;
        for (int i = 0; i < 8; i++) {
            double[] p = projection.project(
                    (i & 1) == 0 ? b.minX : b.maxX,
                    (i & 2) == 0 ? b.minY : b.maxY,
                    (i & 4) == 0 ? b.minZ : b.maxZ);
            if (p == null) {
                return;
            }
            minX = Math.min(minX, p[0]);
            maxX = Math.max(maxX, p[0]);
            minY = Math.min(minY, p[1]);
            maxY = Math.max(maxY, p[1]);
        }
        if (maxX < 0 || maxY < 0 || minX > width || minY > height) {
            return;
        }
        int x0 = (int) Math.floor(minX);
        int y0 = (int) Math.floor(minY);
        int x1 = Math.max(x0 + 2, (int) Math.ceil(maxX));
        int y1 = Math.max(y0 + 2, (int) Math.ceil(maxY));
        rect(x0, y0, x1, y1, color);
    }

    /** Draws text centered on x, with its top at y. */
    public void textCentered(String text, double x, double y, int color) {
        int w = mc.font.width(text);
        graphics.drawString(mc.font, text, (int) x - w / 2, (int) y, color, true);
    }

    /** Interpolated bounding box of an entity for this frame. */
    public AABB entityBox(net.minecraft.world.entity.Entity entity) {
        Vec3 offset = entity.getPosition(partialTick).subtract(entity.position());
        return entity.getBoundingBox().move(offset);
    }
}
