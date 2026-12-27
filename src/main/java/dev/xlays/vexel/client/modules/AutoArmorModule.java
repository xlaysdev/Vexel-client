package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ArmorRank;
import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.client.InventoryActions;
import dev.xlays.vexel.module.Category;
import dev.xlays.vexel.module.InventoryLayout;
import dev.xlays.vexel.module.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Wears the best armor material you carry. Enchantments and durability are not compared. */
public final class AutoArmorModule extends ClientModule {
    private static final EquipmentSlot[] PARTS = {
        EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    private final NumberSetting delay = add(new NumberSetting("Delay Ticks", 5, 0, 40));
    private int cooldown;

    public AutoArmorModule() {
        super("AutoArmor", "Equips the best armor in your inventory.", Category.PLAYER);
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
        for (int part = 0; part < PARTS.length; part++) {
            ItemStack worn = player.getItemBySlot(PARTS[part]);
            if (part == 1 && worn.is(Items.ELYTRA)) {
                continue;
            }
            int bestRank = ArmorRank.rank(part, worn);
            int bestIndex = -1;
            for (int i = 0; i < 36; i++) {
                int rank = ArmorRank.rank(part, inventory.getItem(i));
                if (rank > bestRank) {
                    bestRank = rank;
                    bestIndex = i;
                }
            }
            if (bestIndex >= 0) {
                InventoryActions.swap(mc, player, InventoryLayout.menuSlot(bestIndex), InventoryLayout.armorMenuSlot(part));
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
