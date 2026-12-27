package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.module.Category;
import dev.xlays.vexel.module.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Breaks blocks around you. In creative mode this is instant; in survival it works on one block
 * at a time at normal mining speed, because the server decides how long a block takes to break.
 */
public final class NukerModule extends ClientModule {
    private final NumberSetting range = add(new NumberSetting("Range", 4, 1, 6));
    private final NumberSetting perTick = add(new NumberSetting("Blocks Per Tick", 4, 1, 16));
    private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

    public NukerModule() {
        super("Nuker", "Breaks nearby blocks.", Category.WORLD);
    }

    @Override
    public void onTick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || mc.gameMode == null || mc.screen != null) {
            return;
        }
        BlockPos origin = player.blockPosition();
        int r = range.getInt();
        double maxSq = range.get() * range.get();
        int budget = perTick.getInt();
        for (int dy = r; dy >= -r && budget > 0; dy--) {
            for (int dx = -r; dx <= r && budget > 0; dx++) {
                for (int dz = -r; dz <= r && budget > 0; dz++) {
                    cursor.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
                    BlockState state = mc.level.getBlockState(cursor);
                    if (state.isAir() || state.getDestroySpeed(mc.level, cursor) < 0.0f
                            || player.distanceToSqr(cursor.getX() + 0.5, cursor.getY() + 0.5, cursor.getZ() + 0.5) > maxSq) {
                        continue;
                    }
                    mc.gameMode.startDestroyBlock(cursor.immutable(), Direction.UP);
                    budget--;
                }
            }
        }
    }
}
