package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.client.InventoryActions;
import dev.xlays.vexel.module.Category;
import dev.xlays.vexel.module.InventoryLayout;
import dev.xlays.vexel.module.NumberSetting;
import dev.xlays.vexel.module.SortPlan;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

/** Sorts your main inventory (not the hotbar or armor) once each time you open your inventory screen. */
public final class AutoSortModule extends ClientModule {
    private final NumberSetting delay = add(new NumberSetting("Delay Ticks", 2, 0, 20));
    private final Deque<int[]> plan = new ArrayDeque<>();
    private boolean doneThisOpen;
    private int cooldown;

    public AutoSortModule() {
        super("AutoSort", "Sorts the main inventory when you open it.", Category.PLAYER);
    }

    @Override
    public void onTick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null || !(mc.screen instanceof InventoryScreen)) {
            doneThisOpen = false;
            plan.clear();
            return;
        }
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        if (!doneThisOpen) {
            doneThisOpen = true;
            List<String> keys = new ArrayList<>(27);
            for (int i = 9; i < 36; i++) {
                ItemStack stack = player.getInventory().getItem(i);
                keys.add(stack.isEmpty() ? null
                        : SortPlan.key(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), stack.getCount()));
            }
            plan.addAll(SortPlan.swaps(keys));
        }
        int[] swap = plan.pollFirst();
        if (swap != null) {
            InventoryActions.swap(mc, player, InventoryLayout.menuSlot(9 + swap[0]), InventoryLayout.menuSlot(9 + swap[1]));
            cooldown = delay.getInt();
        }
    }

    @Override
    protected void onDisable() {
        plan.clear();
        doneThisOpen = false;
    }
}
