package dev.xlays.vexel.client.render;

import dev.xlays.vexel.module.LineRaster;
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
    private final GuiGraphics graphics;
    private final Minecraft mc;
    private final Projection projection;
    private final float partialTick;
    private final int width;
    private final int height;
    private final double[] scratch = new double[2];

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

    /**
     * Two-pixel-wide line. It is rasterised on a half-resolution grid and every cell is drawn as a 2x2
     * rectangle, which needs about half as many fills as a one-pixel line and stays clearly visible.
     */
    public void line(double x0, double y0, double x1, double y1, int color) {
        LineRaster.draw(x0 * 0.5, y0 * 0.5, x1 * 0.5, y1 * 0.5, Math.max(1, width / 2), Math.max(1, height / 2),
                (rx0, ry0, rx1, ry1) -> graphics.fill(rx0 * 2, ry0 * 2, rx1 * 2 + 2, ry1 * 2 + 2, color));
    }

    /** Allocation-free projection into {@code out}; false when the point is behind the camera. */
    public boolean projectInto(double x, double y, double z, double[] out) {
        return projection.project(x, y, z, out);
    }

    public void rect(int x0, int y0, int x1, int y1, int color) {
        graphics.fill(x0, y0, x1, y0 + 1, color);
        graphics.fill(x0, y1 - 1, x1, y1, color);
        graphics.fill(x0, y0, x0 + 1, y1, color);
        graphics.fill(x1 - 1, y0, x1, y1, color);
    }

    /** Outline of the screen-space bounds of a world box. Skipped if any corner is behind the camera. */
    public void box(AABB b, int color) {
        box(b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ, color);
    }

    /** Same as {@link #box(AABB, int)} without needing a box object, for per-frame loops over many blocks. */
    public void box(double bMinX, double bMinY, double bMinZ, double bMaxX, double bMaxY, double bMaxZ, int color) {
        double minX = Double.MAX_VALUE;
        double minY = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE;
        double maxY = -Double.MAX_VALUE;
        for (int i = 0; i < 8; i++) {
            boolean ok = projection.project(
                    (i & 1) == 0 ? bMinX : bMaxX,
                    (i & 2) == 0 ? bMinY : bMaxY,
                    (i & 4) == 0 ? bMinZ : bMaxZ,
                    scratch);
            if (!ok) {
                return;
            }
            minX = Math.min(minX, scratch[0]);
            maxX = Math.max(maxX, scratch[0]);
            minY = Math.min(minY, scratch[1]);
            maxY = Math.max(maxY, scratch[1]);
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
