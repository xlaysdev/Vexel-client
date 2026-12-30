package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.client.hooks.Hooks;
import dev.xlays.vexel.module.Category;
import dev.xlays.vexel.module.NumberSetting;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Eats the best hotbar food when your hunger is at or below the setting, then goes back to your old slot. Triggerbot and KillAura pause while it eats and resume right after. */
public final class AutoEatModule extends ClientModule {
    private static final Set<Item> AVOID = Set.of(Items.ROTTEN_FLESH, Items.SPIDER_EYE, Items.PUFFERFISH,
            Items.POISONOUS_POTATO, Items.CHORUS_FRUIT, Items.SUSPICIOUS_STEW);

    private final NumberSetting eatAt = add(new NumberSetting("Eat At Hunger", 14, 1, 19));
    private boolean eating;
    private int previousSlot = -1;

    public AutoEatModule() {
        super("AutoEat", "Eats food from your hotbar when hungry.", Category.PLAYER);
    }

    @Override
    public void onTick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null) {
            return;
        }
        if (!player.isAlive() && eating) {
            stop(mc);
            return;
        }
        boolean hungry = player.getFoodData().getFoodLevel() <= eatAt.getInt();
        if (eating) {
            if (!hungry || mc.screen != null) {
                stop(mc);
            } else {
                mc.options.keyUse.setDown(true);
            }
            return;
        }
        if (!hungry || mc.screen != null || player.isUsingItem() || Hooks.comboActive) {
            return;
        }
        Inventory inventory = player.getInventory();
        int best = -1;
        int bestNutrition = -1;
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = inventory.getItem(slot);
            FoodProperties food = stack.get(DataComponents.FOOD);
            if (food != null && !AVOID.contains(stack.getItem()) && food.nutrition() > bestNutrition) {
                best = slot;
                bestNutrition = food.nutrition();
            }
        }
        if (best >= 0) {
            previousSlot = inventory.getSelectedSlot();
            inventory.setSelectedSlot(best);
            Hooks.pauseCombat = true;
            mc.options.keyUse.setDown(true);
            eating = true;
        }
    }

    private void stop(Minecraft mc) {
        mc.options.keyUse.setDown(false);
        if (mc.player != null && previousSlot >= 0) {
            mc.player.getInventory().setSelectedSlot(previousSlot);
        }
        previousSlot = -1;
        eating = false;
        Hooks.pauseCombat = false;
    }

    @Override
    protected void onDisable() {
        if (eating) {
            stop(Minecraft.getInstance());
        }
    }
}
