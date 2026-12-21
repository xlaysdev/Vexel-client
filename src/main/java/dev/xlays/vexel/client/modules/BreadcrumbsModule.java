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
        double[] previous = null;
        for (Vec3 point : trail) {
            double[] screen = ctx.project(point);
            if (screen != null && previous != null) {
                ctx.line(previous[0], previous[1], screen[0], screen[1], 0xFF55FFFF);
            }
            previous = screen;
        }
    }

    @Override
    protected void onDisable() {
        trail.clear();
    }
}
