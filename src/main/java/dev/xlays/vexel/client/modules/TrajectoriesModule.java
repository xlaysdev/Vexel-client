package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.client.render.RenderContext;
import dev.xlays.vexel.module.Category;
import dev.xlays.vexel.module.TrajectoryMath;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Predicts the flight of a drawn bow and of thrown pearls, snowballs, eggs and potions.
 * Speeds and gravity are vanilla projectile constants; wind-up and shooter motion are ignored.
 */
public final class TrajectoriesModule extends ClientModule {
    private static final int MAX_STEPS = 200;

    public TrajectoriesModule() {
        super("Trajectories", "Predicts where projectiles will land.", Category.RENDER);
    }

    @Override
    public void onRender(RenderContext ctx) {
        Minecraft mc = ctx.mc();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) {
            return;
        }
        ItemStack stack = player.getMainHandItem();
        double speed;
        double gravity;
        if (stack.is(Items.BOW) && player.isUsingItem()) {
            double power = TrajectoryMath.bowPower(player.getTicksUsingItem());
            if (power < 0.1) {
                return;
            }
            speed = power * 3.0;
            gravity = 0.05;
        } else if (stack.is(Items.ENDER_PEARL) || stack.is(Items.SNOWBALL) || stack.is(Items.EGG)) {
            speed = 1.5;
            gravity = 0.03;
        } else if (stack.is(Items.SPLASH_POTION) || stack.is(Items.LINGERING_POTION)) {
            speed = 0.5;
            gravity = 0.05;
        } else {
            return;
        }

        float partial = ctx.partialTick();
        double[] dir = TrajectoryMath.direction(player.getViewYRot(partial), player.getViewXRot(partial));
        Vec3 eye = player.getEyePosition(partial);
        List<double[]> points = TrajectoryMath.simulate(
                eye.x, eye.y - 0.1, eye.z, dir[0] * speed, dir[1] * speed, dir[2] * speed,
                gravity, 0.99, MAX_STEPS,
                (x0, y0, z0, x1, y1, z1) -> mc.level.clip(new ClipContext(new Vec3(x0, y0, z0), new Vec3(x1, y1, z1),
                        ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() != HitResult.Type.MISS);

        double[] previous = null;
        for (double[] point : points) {
            double[] screen = ctx.project(new Vec3(point[0], point[1], point[2]));
            if (screen != null && previous != null) {
                ctx.line(previous[0], previous[1], screen[0], screen[1], 0xFFFFFF55);
            }
            previous = screen;
        }
        if (previous != null) {
            int x = (int) previous[0];
            int y = (int) previous[1];
            ctx.rect(x - 3, y - 3, x + 4, y + 4, 0xFFFF5555);
        }
    }
}
