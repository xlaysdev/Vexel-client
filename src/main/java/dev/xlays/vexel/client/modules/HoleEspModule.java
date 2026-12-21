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

/**
 * One-block holes whose floor and four walls are bedrock (green) or other blast-resistant blocks
 * (yellow). The scan covers one X slab per tick and reuses mutable positions, so it adds no
 * visible spike.
 */
public final class HoleEspModule extends ClientModule {
    private record Hole(BlockPos pos, boolean allBedrock) {
    }

    private static final Direction[] SIDES = {
        Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST
    };
    private static final int TICKS_BETWEEN_SCANS = 10;

    private final NumberSetting radius = add(new NumberSetting("Radius", 8, 2, 16));
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
    private final BlockPos.MutableBlockPos probe = new BlockPos.MutableBlockPos();
    private final List<Hole> building = new ArrayList<>();
    private List<Hole> holes = List.of();
    private BlockPos cycleOrigin = BlockPos.ZERO;
    private int cycleRadius;
    private int slab = Integer.MIN_VALUE;
    private int idleTicks;

    public HoleEspModule() {
        super("HoleESP", "Highlights safe one-block holes.", Category.RENDER);
    }

    @Override
    public void onTick(Minecraft mc) {
        if (mc.level == null || mc.player == null) {
            return;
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
        scanSlab(mc, slab);
        slab++;
        if (slab > cycleRadius) {
            holes = new ArrayList<>(building);
            building.clear();
            slab = Integer.MIN_VALUE;
        }
    }

    private void scanSlab(Minecraft mc, int dx) {
        for (int dy = -3; dy <= 3; dy++) {
            for (int dz = -cycleRadius; dz <= cycleRadius; dz++) {
                pos.set(cycleOrigin.getX() + dx, cycleOrigin.getY() + dy, cycleOrigin.getZ() + dz);
                if (!mc.level.getBlockState(pos).isAir()) {
                    continue;
                }
                probe.set(pos).move(Direction.UP);
                if (!mc.level.getBlockState(probe).isAir()) {
                    continue;
                }
                boolean allSafe = true;
                boolean allBedrock = true;
                for (Direction side : SIDES) {
                    probe.set(pos).move(side);
                    BlockState state = mc.level.getBlockState(probe);
                    if (!isBlastResistant(state)) {
                        allSafe = false;
                        break;
                    }
                    allBedrock &= state.is(Blocks.BEDROCK);
                }
                if (allSafe) {
                    building.add(new Hole(pos.immutable(), allBedrock));
                }
            }
        }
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
        building.clear();
        slab = Integer.MIN_VALUE;
    }
}
