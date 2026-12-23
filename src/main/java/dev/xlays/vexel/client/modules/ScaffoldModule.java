package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.module.Category;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Places a block from your hotbar under your feet whenever there is none. Does not rotate your view. */
public final class ScaffoldModule extends ClientModule {
    private int previousSlot = -1;

    public ScaffoldModule() {
        super("Scaffold", "Places blocks under you as you walk.", Category.WORLD);
    }

    @Override
    public void onTick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || mc.gameMode == null || mc.screen != null) {
            return;
        }
        BlockPos target = player.blockPosition().below();
        if (!mc.level.getBlockState(target).canBeReplaced()) {
            return;
        }
        Inventory inventory = player.getInventory();
        int slot = -1;
        for (int i = 0; i < 9; i++) {
            if (inventory.getItem(i).getItem() instanceof BlockItem) {
                slot = i;
                break;
            }
        }
        if (slot < 0) {
            return;
        }
        for (Direction side : Direction.values()) {
            BlockPos neighbor = target.relative(side);
            BlockState state = mc.level.getBlockState(neighbor);
            if (state.isAir() || state.canBeReplaced()) {
                continue;
            }
            if (previousSlot < 0) {
                previousSlot = inventory.getSelectedSlot();
            }
            inventory.setSelectedSlot(slot);
            Direction face = side.getOpposite();
            Vec3 hit = Vec3.atCenterOf(neighbor).add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
            mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, new BlockHitResult(hit, face, neighbor, false));
            player.swing(InteractionHand.MAIN_HAND);
            return;
        }
    }

    @Override
    protected void onDisable() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && previousSlot >= 0) {
            player.getInventory().setSelectedSlot(previousSlot);
        }
        previousSlot = -1;
    }
}
