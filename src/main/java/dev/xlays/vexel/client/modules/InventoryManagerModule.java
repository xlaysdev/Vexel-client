package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.client.InventoryActions;
import dev.xlays.vexel.module.Category;
import dev.xlays.vexel.module.InventoryLayout;
import dev.xlays.vexel.module.NumberSetting;
import dev.xlays.vexel.module.TextSetting;
import dev.xlays.vexel.module.ToolRank;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;

/**
 * While your inventory screen is open: keeps the best sword, pickaxe, axe, shovel, food and blocks in
 * the hotbar slots you choose (0 = leave alone) and can throw away items you list as junk.
 */
public final class InventoryManagerModule extends ClientModule {
    private enum Slot { SWORD, PICKAXE, AXE, SHOVEL, FOOD, BLOCKS }

    private final NumberSetting sword = add(new NumberSetting("Sword Slot", 1, 0, 9));
    private final NumberSetting pickaxe = add(new NumberSetting("Pickaxe Slot", 2, 0, 9));
    private final NumberSetting axe = add(new NumberSetting("Axe Slot", 3, 0, 9));
    private final NumberSetting shovel = add(new NumberSetting("Shovel Slot", 4, 0, 9));
    private final NumberSetting food = add(new NumberSetting("Food Slot", 0, 0, 9));
    private final NumberSetting blocks = add(new NumberSetting("Blocks Slot", 0, 0, 9));
    private final TextSetting junk = add(new TextSetting("Junk Items", ""));
    private final NumberSetting delay = add(new NumberSetting("Delay Ticks", 3, 0, 20));
    private int cooldown;

    public InventoryManagerModule() {
        super("InventoryManager", "Arranges your hotbar and drops junk while the inventory is open.", Category.PLAYER);
    }

    @Override
    public void onTick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null || !(mc.screen instanceof InventoryScreen)) {
            return;
        }
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        for (Slot kind : Slot.values()) {
            int target = (int) Math.round(setting(kind).get()) - 1;
            if (target < 0 || target > 8) {
                continue;
            }
            int bestIndex = -1;
            int bestScore = score(kind, player.getInventory().getItem(target));
            for (int i = 0; i < 36; i++) {
                int s = score(kind, player.getInventory().getItem(i));
                if (s > bestScore) {
                    bestScore = s;
                    bestIndex = i;
                }
            }
            if (bestIndex >= 0 && bestIndex != target) {
                InventoryActions.swap(mc, player, InventoryLayout.menuSlot(bestIndex), InventoryLayout.menuSlot(target));
                cooldown = delay.getInt();
                return;
            }
        }
        String list = junk.get().trim();
        if (!list.isEmpty()) {
            for (int i = 0; i < 36; i++) {
                ItemStack stack = player.getInventory().getItem(i);
                if (!stack.isEmpty() && isJunk(list, BuiltInRegistries.ITEM.getKey(stack.getItem()).toString())) {
                    InventoryActions.click(mc, player, InventoryLayout.menuSlot(i), ClickType.THROW);
                    cooldown = delay.getInt();
                    return;
                }
            }
        }
    }

    private NumberSetting setting(Slot kind) {
        return switch (kind) {
            case SWORD -> sword;
            case PICKAXE -> pickaxe;
            case AXE -> axe;
            case SHOVEL -> shovel;
            case FOOD -> food;
            case BLOCKS -> blocks;
        };
    }

    private static boolean isJunk(String list, String id) {
        String shortId = id.startsWith("minecraft:") ? id.substring(10) : id;
        for (String entry : list.split(",")) {
            String e = entry.trim();
            if (e.equals(id) || e.equals(shortId)) {
                return true;
            }
        }
        return false;
    }

    /** 0 = does not belong in this slot; higher is better. */
    private static int score(Slot kind, ItemStack stack) {
        if (stack.isEmpty()) {
            return 0;
        }
        String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        switch (kind) {
            case SWORD, PICKAXE, AXE, SHOVEL -> {
                ToolRank.Kind actual = ToolRank.kind(path);
                ToolRank.Kind wanted = ToolRank.Kind.valueOf(kind.name());
                if (actual != wanted) {
                    return 0;
                }
                int durability = stack.isDamageableItem() && stack.getMaxDamage() > 0
                        ? 100 * (stack.getMaxDamage() - stack.getDamageValue()) / stack.getMaxDamage() : 100;
                return 1 + ToolRank.material(path) * 1000 + durability;
            }
            case FOOD -> {
                return stack.has(DataComponents.FOOD) ? 1 + stack.getCount() : 0;
            }
            case BLOCKS -> {
                return stack.getItem() instanceof BlockItem ? 1 + stack.getCount() : 0;
            }
            default -> {
                return 0;
            }
        }
    }

    @Override
    protected void onDisable() {
        cooldown = 0;
    }
}
