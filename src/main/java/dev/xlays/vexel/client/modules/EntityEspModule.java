package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.client.render.RenderContext;
import dev.xlays.vexel.module.BoolSetting;
import dev.xlays.vexel.module.Category;
import dev.xlays.vexel.module.NumberSetting;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

/** Draws a box and name around entities. A box overlay, not a model outline. */
public final class EntityEspModule extends ClientModule {
    private static final int PLAYER = 0xFFFF5555;
    private static final int HOSTILE = 0xFFFFAA00;
    private static final int ANIMAL = 0xFF55FF55;
    private static final int ITEM = 0xFF55FFFF;

    private final BoolSetting players = add(new BoolSetting("Players", true));
    private final BoolSetting hostiles = add(new BoolSetting("Hostile Mobs", true));
    private final BoolSetting animals = add(new BoolSetting("Animals", false));
    private final BoolSetting items = add(new BoolSetting("Items", false));
    private final BoolSetting names = add(new BoolSetting("Names", true));
    private final NumberSetting range = add(new NumberSetting("Range", 128, 8, 256));

    public EntityEspModule() {
        super("EntityESP", "Boxes around players, mobs and items.", Category.RENDER);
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
            int color = colorFor(entity);
            if (color == 0) {
                continue;
            }
            AABB box = ctx.entityBox(entity);
            ctx.box(box, color);
            if (names.get()) {
                double[] top = ctx.project(box.getCenter().add(0, box.getYsize() / 2.0 + 0.2, 0));
                if (top != null) {
                    ctx.textCentered(entity.getName().getString(), top[0], top[1] - 9, color);
                }
            }
        }
    }

    private int colorFor(Entity entity) {
        if (entity instanceof Player) {
            return players.get() ? PLAYER : 0;
        }
        if (entity instanceof Enemy) {
            return hostiles.get() ? HOSTILE : 0;
        }
        if (entity instanceof Animal) {
            return animals.get() ? ANIMAL : 0;
        }
        if (entity instanceof ItemEntity) {
            return items.get() ? ITEM : 0;
        }
        return 0;
    }
}
