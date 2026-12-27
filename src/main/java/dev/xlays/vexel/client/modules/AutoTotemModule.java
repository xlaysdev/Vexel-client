package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.module.Category;
import dev.xlays.vexel.module.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Items;

/** Keeps a totem of undying in the offhand. */
public final class AutoTotemModule extends ClientModule {
    /** Vanilla player-inventory menu layout: 9-35 main inventory, 36-44 hotbar. */
    private static final int MENU_HOTBAR_START = 36;
    private static final int SWAP_WITH_OFFHAND = 40;

    private final NumberSetting delay = add(new NumberSetting("Delay Ticks", 2, 0, 20));
    private int cooldown;

    public AutoTotemModule() {
        super("AutoTotem", "Moves a totem of undying into your offhand.", Category.PLAYER);
    }

    @Override
    public void onTick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null || mc.gameMode == null || mc.screen != null) {
            return;
        }
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        if (player.getOffhandItem().is(Items.TOTEM_OF_UNDYING)) {
            return;
        }
        Inventory inventory = player.getInventory();
        for (int i = 0; i < 36; i++) {
            if (inventory.getItem(i).is(Items.TOTEM_OF_UNDYING)) {
                int menuSlot = i < 9 ? MENU_HOTBAR_START + i : i;
                mc.gameMode.handleInventoryMouseClick(
                        player.inventoryMenu.containerId, menuSlot, SWAP_WITH_OFFHAND, ClickType.SWAP, player);
                cooldown = delay.getInt();
                return;
            }
        }
    }

    @Override
    protected void onDisable() {
        cooldown = 0;
    }
}
