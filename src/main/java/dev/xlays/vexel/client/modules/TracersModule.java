package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.client.render.RenderContext;
import dev.xlays.vexel.module.BoolSetting;
import dev.xlays.vexel.module.Category;
import dev.xlays.vexel.module.NumberSetting;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

/** Lines from the bottom of the screen to entities in front of you. */
public final class TracersModule extends ClientModule {
    private final BoolSetting players = add(new BoolSetting("Players", true));
    private final BoolSetting hostiles = add(new BoolSetting("Hostile Mobs", false));
    private final NumberSetting range = add(new NumberSetting("Range", 128, 8, 256));

    public TracersModule() {
        super("Tracers", "Lines pointing to entities.", Category.RENDER);
    }

    @Override
    public void onRender(RenderContext ctx) {
        var mc = ctx.mc();
        if (mc.level == null || mc.player == null) {
            return;
        }
        double maxSq = range.get() * range.get();
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity == mc.player || mc.player.distanceToSqr(entity) > maxSq) {
                continue;
            }
            int color;
            if (entity instanceof Player && players.get()) {
                color = 0xFFFF5555;
            } else if (entity instanceof Enemy && hostiles.get()) {
                color = 0xFFFFAA00;
            } else {
                continue;
            }
            double[] p = ctx.project(ctx.entityBox(entity).getCenter());
            if (p != null) {
                ctx.line(ctx.width() / 2.0, ctx.height(), p[0], p[1], color);
            }
        }
    }
}
