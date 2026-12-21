package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.client.render.RenderContext;
import dev.xlays.vexel.module.Category;
import dev.xlays.vexel.module.NumberSetting;
import dev.xlays.vexel.module.TextSetting;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;

/**
 * Boxes around blocks from a list of block ids, within a radius of the player.
 *
 * <p>Performance: the volume is scanned one X slab per tick (about 1,000 blocks) instead of all at
 * once, and each distinct block is matched against the id list only once and then cached.
 */
public final class BlockEspModule extends ClientModule {
    private static final int MAX_RESULTS = 400;
    private static final int TICKS_BETWEEN_SCANS = 20;

    private final TextSetting blocks = add(new TextSetting("Blocks",
            "minecraft:diamond_ore,minecraft:deepslate_diamond_ore,minecraft:ancient_debris"));
    private final NumberSetting radius = add(new NumberSetting("Radius", 16, 4, 32));

    private final Map<Block, Boolean> matchCache = new HashMap<>();
    private final List<BlockPos> building = new ArrayList<>();
    private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
    private List<BlockPos> found = List.of();
    private Set<String> wanted = Set.of();
    private String parsedFor;
    private BlockPos cycleOrigin = BlockPos.ZERO;
    private int cycleRadius;
    private int slab = Integer.MIN_VALUE;
    private int idleTicks;

    public BlockEspModule() {
        super("BlockESP", "Highlights blocks from the Blocks list (comma-separated ids).", Category.RENDER);
    }

    @Override
    public void onTick(Minecraft mc) {
        if (mc.level == null || mc.player == null) {
            return;
        }
        String text = blocks.get();
        if (!text.equals(parsedFor)) {
            parse(text);
        }
        if (slab == Integer.MIN_VALUE) {
            if (idleTicks++ < TICKS_BETWEEN_SCANS) {
                return;
            }
            idleTicks = 0;
            cycleOrigin = mc.player.blockPosition();
            cycleRadius = radius.getInt();
            slab = -cycleRadius;
            building.clear();
        }
        if (!wanted.isEmpty()) {
            scanSlab(mc, slab);
        }
        slab++;
        if (slab > cycleRadius) {
            found = new ArrayList<>(building);
            building.clear();
            slab = Integer.MIN_VALUE;
        }
    }

    private void parse(String text) {
        Set<String> ids = new HashSet<>();
        for (String id : text.split(",")) {
            String trimmed = id.trim().toLowerCase(Locale.ROOT);
            if (!trimmed.isEmpty()) {
                ids.add(trimmed.contains(":") ? trimmed : "minecraft:" + trimmed);
            }
        }
        wanted = ids;
        parsedFor = text;
        matchCache.clear();
        building.clear();
        found = List.of();
        slab = Integer.MIN_VALUE;
        idleTicks = TICKS_BETWEEN_SCANS;
    }

    private void scanSlab(Minecraft mc, int dx) {
        int r = cycleRadius;
        for (int dy = -r; dy <= r; dy++) {
            for (int dz = -r; dz <= r; dz++) {
                if (building.size() >= MAX_RESULTS) {
                    return;
                }
                cursor.set(cycleOrigin.getX() + dx, cycleOrigin.getY() + dy, cycleOrigin.getZ() + dz);
                Block block = mc.level.getBlockState(cursor).getBlock();
                if (matches(block)) {
                    building.add(cursor.immutable());
                }
            }
        }
    }

    private boolean matches(Block block) {
        Boolean cached = matchCache.get(block);
        if (cached == null) {
            cached = wanted.contains(BuiltInRegistries.BLOCK.getKey(block).toString());
            matchCache.put(block, cached);
        }
        return cached;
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
        building.clear();
        slab = Integer.MIN_VALUE;
    }
}
