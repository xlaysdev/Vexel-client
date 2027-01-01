package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.client.render.RenderContext;
import dev.xlays.vexel.module.Category;
import dev.xlays.vexel.module.NumberSetting;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/** Draws the path you have walked. */
public final class BreadcrumbsModule extends ClientModule {
    private static final double MIN_STEP_SQ = 0.25 * 0.25;

    private final NumberSetting length = add(new NumberSetting("Points", 300, 20, 2000));
    private static final double MIN_SEGMENT_PX_SQ = 4.0 * 4.0;
    private final double[] scratch = new double[2];
    private final Deque<Vec3> trail = new ArrayDeque<>();
    private Object lastLevel;

    public BreadcrumbsModule() {
        super("Breadcrumbs", "Shows your movement trail.", Category.RENDER);
    }

    @Override
    public void onTick(Minecraft mc) {
        if (mc.player == null) {
            return;
        }
        if (mc.level != lastLevel) {
            trail.clear();
            lastLevel = mc.level;
        }
        Vec3 now = mc.player.position().add(0, 0.1, 0);
        if (trail.isEmpty() || trail.peekLast().distanceToSqr(now) >= MIN_STEP_SQ) {
            trail.addLast(now);
        }
        while (trail.size() > length.getInt()) {
            trail.removeFirst();
        }
    }

    @Override
    public void onRender(RenderContext ctx) {
        boolean havePrevious = false;
        double px = 0;
        double py = 0;
        for (Vec3 point : trail) {
            if (!ctx.projectInto(point.x, point.y, point.z, scratch)) {
                havePrevious = false;
                continue;
            }
            double x = scratch[0];
            double y = scratch[1];
            if (havePrevious) {
                double dx = x - px;
                double dy = y - py;
                if (dx * dx + dy * dy < MIN_SEGMENT_PX_SQ) {
                    continue;
                }
                boolean offLeft = x < 0 && px < 0;
                boolean offRight = x > ctx.width() && px > ctx.width();
                boolean offTop = y < 0 && py < 0;
                boolean offBottom = y > ctx.height() && py > ctx.height();
                if (!(offLeft || offRight || offTop || offBottom)) {
                    ctx.line(px, py, x, y, 0xFF55FFFF);
                }
            }
            px = x;
            py = y;
            havePrevious = true;
        }
    }

    @Override
    protected void onDisable() {
        trail.clear();
    }
}
