package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.client.render.RenderContext;
import dev.xlays.vexel.module.BoolSetting;
import dev.xlays.vexel.module.Category;
import dev.xlays.vexel.module.NumberSetting;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.entity.TrialSpawnerBlockEntity;
import net.minecraft.world.level.block.entity.vault.VaultBlockEntity;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Finds structure markers inside chunks the server has already sent you: monster spawners (dungeons,
 * mineshafts, fortresses), trial spawners and vaults (trial chambers) and suspicious sand/gravel
 * (archaeology sites). It cannot see chunks that are not loaded and does not know the world seed.
 */
public final class StructureFinderModule extends ClientModule {
    private record Spot(BlockPos pos, String label, int color) {
    }

    private static final int SCAN_INTERVAL_TICKS = 20;

    private final NumberSetting chunkRange = add(new NumberSetting("Range (chunks)", 12, 2, 32));
    private final BoolSetting spawners = add(new BoolSetting("Spawners", true));
    private final BoolSetting trials = add(new BoolSetting("Trial Chambers", true));
    private final BoolSetting archaeology = add(new BoolSetting("Suspicious Blocks", true));
    private final BoolSetting labels = add(new BoolSetting("Labels", true));
    private volatile List<Spot> spots = List.of();
    private int ticks;

    public StructureFinderModule() {
        super("StructureFinder", "Marks spawners, trial chambers and archaeology sites in loaded chunks.",
                Category.WORLD);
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
                    Spot spot = classify(entity);
                    if (spot != null) {
                        found.add(spot);
                    }
                }
            }
        }
        spots = found;
    }

    private Spot classify(BlockEntity entity) {
        BlockPos pos = entity.getBlockPos();
        if (spawners.get() && entity instanceof SpawnerBlockEntity) {
            return new Spot(pos, "Spawner", 0xFFFF5555);
        }
        if (trials.get() && entity instanceof TrialSpawnerBlockEntity) {
            return new Spot(pos, "Trial Spawner", 0xFF55FFFF);
        }
        if (trials.get() && entity instanceof VaultBlockEntity) {
            return new Spot(pos, "Vault", 0xFF55FF55);
        }
        if (archaeology.get() && entity instanceof BrushableBlockEntity) {
            return new Spot(pos, "Suspicious", 0xFFFFD27F);
        }
        return null;
    }

    @Override
    public void onRender(RenderContext ctx) {
        Vec3 eye = ctx.mc().player == null ? Vec3.ZERO : ctx.mc().player.getEyePosition();
        for (Spot spot : spots) {
            ctx.box(new AABB(spot.pos()), spot.color());
            if (labels.get()) {
                Vec3 center = Vec3.atCenterOf(spot.pos()).add(0.0, 1.0, 0.0);
                double[] p = ctx.project(center);
                if (p != null) {
                    int dist = (int) Math.round(eye.distanceTo(center));
                    ctx.textCentered(spot.label() + " " + dist + "m", p[0], p[1], spot.color());
                }
            }
        }
    }

    @Override
    protected void onDisable() {
        spots = List.of();
    }
}
