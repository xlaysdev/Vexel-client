package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.module.Category;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** Adds the item id and durability to every tooltip. */
public final class BetterTooltipsModule extends ClientModule {
    public BetterTooltipsModule() {
        super("BetterTooltips", "Adds item id and durability to tooltips.", Category.RENDER);
    }

    @Override
    public void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (stack.isEmpty()) {
            return;
        }
        if (stack.isDamageableItem()) {
            int max = stack.getMaxDamage();
            int left = max - stack.getDamageValue();
            int percent = max == 0 ? 0 : Math.round(100f * left / max);
            event.getToolTip().add(Component.literal("Durability: " + left + " / " + max + " (" + percent + "%)")
                    .withStyle(ChatFormatting.GRAY));
        }
        event.getToolTip().add(Component.literal(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString())
                .withStyle(ChatFormatting.DARK_GRAY));
    }
}
