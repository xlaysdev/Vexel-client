package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.client.render.RenderContext;
import dev.xlays.vexel.module.Category;
import dev.xlays.vexel.module.NumberSetting;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** One-block holes whose floor and four walls are bedrock (green) or other blast-resistant blocks (yellow). */
public final class HoleEspModule extends ClientModule {
    private record Hole(BlockPos pos, boolean allBedrock) {
    }

    private static final int SCAN_INTERVAL_TICKS = 10;

    private final NumberSetting radius = add(new NumberSetting("Radius", 8, 2, 16));
    private volatile List<Hole> holes = List.of();
    private int ticks;

    public HoleEspModule() {
        super("HoleESP", "Highlights safe one-block holes.", Category.RENDER);
    }

    @Override
    public void onTick(Minecraft mc) {
        if (mc.level == null || mc.player == null || ticks++ % SCAN_INTERVAL_TICKS != 0) {
            return;
        }
        BlockPos origin = mc.player.blockPosition();
        int r = radius.getInt();
        List<Hole> result = new ArrayList<>();
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -3; dy <= 3; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    BlockPos pos = origin.offset(dx, dy, dz);
                    if (!mc.level.getBlockState(pos).isAir() || !mc.level.getBlockState(pos.above()).isAir()) {
                        continue;
                    }
                    BlockPos[] around = {pos.below(), pos.relative(Direction.NORTH), pos.relative(Direction.SOUTH),
                        pos.relative(Direction.EAST), pos.relative(Direction.WEST)};
                    boolean allSafe = true;
                    boolean allBedrock = true;
                    for (BlockPos neighbor : around) {
                        BlockState state = mc.level.getBlockState(neighbor);
                        if (!isBlastResistant(state)) {
                            allSafe = false;
                            break;
                        }
                        allBedrock &= state.is(Blocks.BEDROCK);
                    }
                    if (allSafe) {
                        result.add(new Hole(pos, allBedrock));
                    }
                }
            }
        }
        holes = result;
    }

    private static boolean isBlastResistant(BlockState state) {
        return state.is(Blocks.BEDROCK) || state.is(Blocks.OBSIDIAN) || state.is(Blocks.CRYING_OBSIDIAN)
                || state.is(Blocks.RESPAWN_ANCHOR) || state.is(Blocks.ENDER_CHEST);
    }

    @Override
    public void onRender(RenderContext ctx) {
        for (Hole hole : holes) {
            BlockPos p = hole.pos();
            AABB floor = new AABB(p.getX(), p.getY(), p.getZ(), p.getX() + 1, p.getY() + 0.1, p.getZ() + 1);
            ctx.box(floor, hole.allBedrock() ? 0xFF55FF55 : 0xFFFFFF55);
        }
    }

    @Override
    protected void onDisable() {
        holes = List.of();
    }
}
