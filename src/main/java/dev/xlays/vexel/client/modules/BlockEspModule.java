package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.client.render.RenderContext;
import dev.xlays.vexel.module.Category;
import dev.xlays.vexel.module.BlockListSetting;
import dev.xlays.vexel.module.NumberSetting;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;

/**
 * Boxes around blocks from a list of block ids, within a radius of the player.
 *
 * <p>Performance: the volume is scanned one X slab per tick (about 1,000 blocks) instead of all at
 * once, and each distinct block is matched against the id list only once and then cached.
 */
public final class BlockEspModule extends ClientModule {
    private static final int MAX_RESULTS = 400;
    private static final int TICKS_BETWEEN_SCANS = 20;

    private final BlockListSetting blocks = add(new BlockListSetting("Blocks",
            "minecraft:diamond_ore,minecraft:deepslate_diamond_ore,minecraft:ancient_debris"));
    private final NumberSetting radius = add(new NumberSetting("Radius", 16, 4, 32));

    private final Map<Block, Boolean> matchCache = new HashMap<>();
    private final List<BlockPos> building = new ArrayList<>();
    private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
    private List<BlockPos> found = List.of();
    private Set<String> wanted = Set.of();
    private int parsedVersion = -1;
    private BlockPos cycleOrigin = BlockPos.ZERO;
    private int cycleRadius;
    private int slab = Integer.MIN_VALUE;
    private int idleTicks;

    public BlockEspModule() {
        super("BlockESP", "Highlights the blocks you pick in the Blocks list (ores by default).", Category.RENDER);
    }

    @Override
    public void onTick(Minecraft mc) {
        if (mc.level == null || mc.player == null) {
            return;
        }
        if (blocks.version() != parsedVersion) {
            parse();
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

    private void parse() {
        wanted = Set.copyOf(blocks.ids());
        parsedVersion = blocks.version();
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
            ctx.box(pos.getX(), pos.getY(), pos.getZ(), pos.getX() + 1.0, pos.getY() + 1.0, pos.getZ() + 1.0, 0xFF55FFFF);
        }
    }

    @Override
    protected void onDisable() {
        found = List.of();
        building.clear();
        slab = Integer.MIN_VALUE;
    }
}
