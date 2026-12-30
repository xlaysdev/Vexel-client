package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.module.BoolSetting;
import dev.xlays.vexel.module.Category;
import dev.xlays.vexel.module.ModeSetting;
import dev.xlays.vexel.module.NumberSetting;
import dev.xlays.vexel.module.SellRules;
import dev.xlays.vexel.module.TextSetting;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;

/**
 * Opens a sell screen (for example the /sellgui command many servers have), shift-clicks the items
 * you allow into it, then closes it so the plugin sells them. Tools, weapons, armor and enchanted
 * items are never moved, and neither is anything on the Keep list (cooked beef by default).
 */
public final class AutoSellModule extends ClientModule {
    private enum State { IDLE, WAIT_SCREEN, SELLING, CLOSING }

    private final TextSetting command = add(new TextSetting("Command", "/sellgui"));
    private final ModeSetting trigger = add(new ModeSetting("Trigger", "Inventory Full", "Inventory Full", "Timer"));
    private final NumberSetting fullAt = add(new NumberSetting("Full At Used Slots", 33, 1, 36));
    private final NumberSetting intervalSeconds = add(new NumberSetting("Timer Seconds", 60, 10, 900));
    private final NumberSetting cooldownSeconds = add(new NumberSetting("Cooldown Seconds", 20, 5, 600));
    private final TextSetting keep = add(new TextSetting("Keep Items", "cooked_beef"));
    private final BoolSetting includeHotbar = add(new BoolSetting("Include Hotbar", false));
    private final NumberSetting clickDelay = add(new NumberSetting("Click Delay Ticks", 1, 0, 10));

    private State state = State.IDLE;
    private int wait;
    private int cooldown;
    private int timerTicks;
    private int clickCooldown;
    private final Deque<Integer> queue = new ArrayDeque<>();

    public AutoSellModule() {
        super("AutoSell", "Sells blocks and normal items through /sellgui (never tools, armor or steak).", Category.PLAYER);
    }

    @Override
    public void onTick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null || mc.gameMode == null || !player.isAlive()) {
            reset();
            return;
        }
        if (cooldown > 0) {
            cooldown--;
        }
        switch (state) {
            case IDLE -> idle(mc, player);
            case WAIT_SCREEN -> waitScreen(mc, player);
            case SELLING -> selling(mc, player);
            case CLOSING -> {
                if (wait-- <= 0) {
                    player.closeContainer();
                    finish();
                }
            }
        }
    }

    private void idle(Minecraft mc, LocalPlayer player) {
        if (mc.screen != null || cooldown > 0 || SellRules.commandText(command.get()).isEmpty()) {
            return;
        }
        boolean due;
        if (trigger.is("Timer")) {
            due = ++timerTicks >= (int) Math.round(intervalSeconds.get() * 20.0);
        } else {
            due = usedSlots(player) >= fullAt.getInt();
        }
        if (due && hasSellable(player)) {
            timerTicks = 0;
            player.connection.sendCommand(SellRules.commandText(command.get()));
            state = State.WAIT_SCREEN;
            wait = 60;
        } else if (due) {
            timerTicks = 0;
        }
    }

    private void waitScreen(Minecraft mc, LocalPlayer player) {
        if (mc.screen instanceof ContainerScreen && player.containerMenu != player.inventoryMenu) {
            AbstractContainerMenu menu = player.containerMenu;
            queue.clear();
            int total = menu.slots.size();
            int playerStart = total - 36;
            for (int i = 0; i < 36; i++) {
                int inv = i < 27 ? 9 + i : i - 27;
                if ((inv < 9 && !includeHotbar.get()) || !sellable(player.getInventory().getItem(inv))) {
                    continue;
                }
                queue.add(playerStart + i);
            }
            state = State.SELLING;
            clickCooldown = 0;
            return;
        }
        if (wait-- <= 0) {
            finish();
        }
    }

    private void selling(Minecraft mc, LocalPlayer player) {
        if (!(mc.screen instanceof ContainerScreen) || player.containerMenu == player.inventoryMenu) {
            finish();
            return;
        }
        if (clickCooldown > 0) {
            clickCooldown--;
            return;
        }
        Integer slot = queue.pollFirst();
        if (slot == null) {
            state = State.CLOSING;
            wait = 3;
            return;
        }
        AbstractContainerMenu menu = player.containerMenu;
        if (slot < menu.slots.size() && sellable(menu.slots.get(slot).getItem())) {
            mc.gameMode.handleInventoryMouseClick(menu.containerId, slot, 0, ClickType.QUICK_MOVE, player);
            clickCooldown = clickDelay.getInt();
        }
    }

    private boolean sellable(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        boolean enchanted = !stack.getOrDefault(DataComponents.ENCHANTMENTS,
                net.minecraft.world.item.enchantment.ItemEnchantments.EMPTY).isEmpty();
        return SellRules.shouldSell(path, stack.isDamageableItem(), enchanted, keep.get());
    }

    private boolean hasSellable(LocalPlayer player) {
        for (int i = includeHotbar.get() ? 0 : 9; i < 36; i++) {
            if (sellable(player.getInventory().getItem(i))) {
                return true;
            }
        }
        return false;
    }

    private static int usedSlots(LocalPlayer player) {
        int used = 0;
        for (int i = 0; i < 36; i++) {
            if (!player.getInventory().getItem(i).isEmpty()) {
                used++;
            }
        }
        return used;
    }

    private void finish() {
        state = State.IDLE;
        queue.clear();
        cooldown = (int) Math.round(cooldownSeconds.get() * 20.0);
    }

    private void reset() {
        state = State.IDLE;
        queue.clear();
        timerTicks = 0;
    }

    @Override
    protected void onDisable() {
        reset();
        cooldown = 0;
    }
}
