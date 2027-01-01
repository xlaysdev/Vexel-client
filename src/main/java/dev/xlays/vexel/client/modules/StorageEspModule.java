package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.client.render.RenderContext;
import dev.xlays.vexel.module.Category;
import dev.xlays.vexel.module.NumberSetting;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.entity.TrappedChestBlockEntity;

/** Boxes around chests, ender chests, barrels and shulker boxes in loaded chunks. */
public final class StorageEspModule extends ClientModule {
    private record Spot(BlockPos pos, int color) {
    }

    private static final int SCAN_INTERVAL_TICKS = 10;

    private final NumberSetting chunkRange = add(new NumberSetting("Range (chunks)", 6, 1, 16));
    private volatile List<Spot> spots = List.of();
    private int ticks;

    public StorageEspModule() {
        super("StorageESP", "Highlights storage blocks.", Category.RENDER);
    }

    @Override
    public void onTick(Minecraft mc) {
        if (mc.level == null || mc.player == null || ticks++ % SCAN_INTERVAL_TICKS != 0) {
            return;
        }
        int centerX = mc.player.blockPosition().getX() >> 4;
        int centerZ = mc.player.blockPosition().getZ() >> 4;
        int r = chunkRange.getInt();
        List<Spot> found = new ArrayList<>();
        for (int cx = centerX - r; cx <= centerX + r; cx++) {
            for (int cz = centerZ - r; cz <= centerZ + r; cz++) {
                ChunkAccess access = mc.level.getChunk(cx, cz, ChunkStatus.FULL, false);
                if (!(access instanceof LevelChunk chunk)) {
                    continue;
                }
                for (BlockEntity entity : chunk.getBlockEntities().values()) {
                    int color = colorOf(entity);
                    if (color != 0) {
                        found.add(new Spot(entity.getBlockPos(), color));
                    }
                }
            }
        }
        spots = found;
    }

    private static int colorOf(BlockEntity entity) {
        if (entity instanceof TrappedChestBlockEntity) {
            return 0xFFFF5555;
        }
        if (entity instanceof ChestBlockEntity) {
            return 0xFFFFAA00;
        }
        if (entity instanceof EnderChestBlockEntity) {
            return 0xFFAA55FF;
        }
        if (entity instanceof BarrelBlockEntity) {
            return 0xFFCC7722;
        }
        if (entity instanceof ShulkerBoxBlockEntity) {
            return 0xFFFF55FF;
        }
        return 0;
    }

    @Override
    public void onRender(RenderContext ctx) {
        for (Spot spot : spots) {
            ctx.box(spot.pos().getX(), spot.pos().getY(), spot.pos().getZ(), spot.pos().getX() + 1.0,
                    spot.pos().getY() + 1.0, spot.pos().getZ() + 1.0, spot.color());
        }
    }

    @Override
    protected void onDisable() {
        spots = List.of();
    }
}
