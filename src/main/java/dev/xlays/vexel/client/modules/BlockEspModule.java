package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.client.render.RenderContext;
import dev.xlays.vexel.module.Category;
import dev.xlays.vexel.module.NumberSetting;
import dev.xlays.vexel.module.TextSetting;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.phys.AABB;

/** Boxes around blocks from a list of block ids, within a radius of the player. */
public final class BlockEspModule extends ClientModule {
    private static final int MAX_RESULTS = 400;
    private static final int SCAN_INTERVAL_TICKS = 20;

    private final TextSetting blocks = add(new TextSetting("Blocks",
            "minecraft:diamond_ore,minecraft:deepslate_diamond_ore,minecraft:ancient_debris"));
    private final NumberSetting radius = add(new NumberSetting("Radius", 16, 4, 32));
    private volatile List<BlockPos> found = List.of();
    private int ticks;

    public BlockEspModule() {
        super("BlockESP", "Highlights blocks from the Blocks list (comma-separated ids).", Category.RENDER);
    }

    @Override
    public void onTick(Minecraft mc) {
        if (mc.level == null || mc.player == null || ticks++ % SCAN_INTERVAL_TICKS != 0) {
            return;
        }
        Set<String> wanted = new HashSet<>();
        for (String id : blocks.get().split(",")) {
            String trimmed = id.trim().toLowerCase(Locale.ROOT);
            if (!trimmed.isEmpty()) {
                wanted.add(trimmed.contains(":") ? trimmed : "minecraft:" + trimmed);
            }
        }
        List<BlockPos> result = new ArrayList<>();
        if (!wanted.isEmpty()) {
            BlockPos origin = mc.player.blockPosition();
            int r = radius.getInt();
            BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
            outer:
            for (int dx = -r; dx <= r; dx++) {
                for (int dy = -r; dy <= r; dy++) {
                    for (int dz = -r; dz <= r; dz++) {
                        cursor.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
                        var block = mc.level.getBlockState(cursor).getBlock();
                        if (wanted.contains(BuiltInRegistries.BLOCK.getKey(block).toString())) {
                            result.add(cursor.immutable());
                            if (result.size() >= MAX_RESULTS) {
                                break outer;
                            }
                        }
                    }
                }
            }
        }
        found = result;
    }

    @Override
    public void onRender(RenderContext ctx) {
        for (BlockPos pos : found) {
            ctx.box(new AABB(pos), 0xFF55FFFF);
        }
    }

    @Override
    protected void onDisable() {
        found = List.of();
    }
}
