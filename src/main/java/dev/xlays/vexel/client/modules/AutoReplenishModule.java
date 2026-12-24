package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.client.InventoryActions;
import dev.xlays.vexel.module.Category;
import dev.xlays.vexel.module.InventoryLayout;
import dev.xlays.vexel.module.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;

/** Tops up a low hotbar stack from a matching stack in the main inventory. */
public final class AutoReplenishModule extends ClientModule {
    private final NumberSetting threshold = add(new NumberSetting("Refill Below", 16, 1, 63));
    private final NumberSetting delay = add(new NumberSetting("Delay Ticks", 4, 0, 40));
    private int cooldown;

    public AutoReplenishModule() {
        super("AutoReplenish", "Refills hotbar stacks from your inventory.", Category.PLAYER);
    }

    @Override
    public void onTick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null || mc.screen != null) {
            return;
        }
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.isEmpty() || stack.getMaxStackSize() <= 1 || stack.getCount() >= threshold.getInt()
                    || stack.getCount() >= stack.getMaxStackSize()) {
                continue;
            }
            for (int i = 9; i < 36; i++) {
                if (ItemStack.isSameItemSameComponents(stack, inventory.getItem(i))) {
                    InventoryActions.click(mc, player, InventoryLayout.menuSlot(i), ClickType.QUICK_MOVE);
                    cooldown = delay.getInt();
                    return;
                }
            }
        }
    }

    @Override
    protected void onDisable() {
        cooldown = 0;
    }
}
