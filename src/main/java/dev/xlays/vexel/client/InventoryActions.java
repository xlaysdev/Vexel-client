package dev.xlays.vexel.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.inventory.ClickType;

/** Container clicks on the player's own inventory menu (container id 0). Slot numbers: see InventoryLayout. */
public final class InventoryActions {
    private InventoryActions() {
    }

    public static void click(Minecraft mc, LocalPlayer player, int menuSlot, ClickType type) {
        if (mc.gameMode != null) {
            mc.gameMode.handleInventoryMouseClick(player.inventoryMenu.containerId, menuSlot, 0, type, player);
        }
    }

    /** Exchanges the stacks in two menu slots using three pickup clicks (pick up, drop onto, put the other back). */
    public static void swap(Minecraft mc, LocalPlayer player, int fromMenuSlot, int toMenuSlot) {
        click(mc, player, fromMenuSlot, ClickType.PICKUP);
        click(mc, player, toMenuSlot, ClickType.PICKUP);
        click(mc, player, fromMenuSlot, ClickType.PICKUP);
    }
}
