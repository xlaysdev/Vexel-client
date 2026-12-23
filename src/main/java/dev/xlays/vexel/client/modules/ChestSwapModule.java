package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ArmorRank;
import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.client.InventoryActions;
import dev.xlays.vexel.module.Category;
import dev.xlays.vexel.module.InventoryLayout;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** One-shot: switches between an elytra and your best chestplate, then turns itself off. */
public final class ChestSwapModule extends ClientModule {
    public ChestSwapModule() {
        super("ChestSwap", "Swaps elytra and chestplate once.", Category.PLAYER);
    }

    @Override
    public void onTick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null) {
            return;
        }
        boolean wearingElytra = player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA);
        Inventory inventory = player.getInventory();
        int target = -1;
        int targetRank = -1;
        for (int i = 0; i < 36; i++) {
            ItemStack stack = inventory.getItem(i);
            if (wearingElytra) {
                int rank = ArmorRank.rank(1, stack);
                if (rank > targetRank) {
                    targetRank = rank;
                    target = i;
                }
            } else if (stack.is(Items.ELYTRA)) {
                target = i;
                break;
            }
        }
        if (target >= 0) {
            InventoryActions.swap(mc, player, InventoryLayout.menuSlot(target), InventoryLayout.armorMenuSlot(1));
        }
        setEnabled(false);
    }
}
