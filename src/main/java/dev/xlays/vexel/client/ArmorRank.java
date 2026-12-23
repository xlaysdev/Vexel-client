package dev.xlays.vexel.client;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Orders armor by material only (enchantments and durability are ignored). Parts: 0 head, 1 chest,
 * 2 legs, 3 feet. A higher rank is better.
 */
public final class ArmorRank {
    private static final Item[][] TIERS = {
        {Items.LEATHER_HELMET, Items.TURTLE_HELMET, Items.GOLDEN_HELMET, Items.CHAINMAIL_HELMET,
            Items.IRON_HELMET, Items.DIAMOND_HELMET, Items.NETHERITE_HELMET},
        {Items.LEATHER_CHESTPLATE, Items.GOLDEN_CHESTPLATE, Items.CHAINMAIL_CHESTPLATE,
            Items.IRON_CHESTPLATE, Items.DIAMOND_CHESTPLATE, Items.NETHERITE_CHESTPLATE},
        {Items.LEATHER_LEGGINGS, Items.GOLDEN_LEGGINGS, Items.CHAINMAIL_LEGGINGS,
            Items.IRON_LEGGINGS, Items.DIAMOND_LEGGINGS, Items.NETHERITE_LEGGINGS},
        {Items.LEATHER_BOOTS, Items.GOLDEN_BOOTS, Items.CHAINMAIL_BOOTS,
            Items.IRON_BOOTS, Items.DIAMOND_BOOTS, Items.NETHERITE_BOOTS},
    };

    private ArmorRank() {
    }

    /** Rank of a stack for an armor part, or -1 if it is empty or not armor for that part. */
    public static int rank(int part, ItemStack stack) {
        if (stack.isEmpty()) {
            return -1;
        }
        Item[] tier = TIERS[part];
        for (int i = 0; i < tier.length; i++) {
            if (stack.is(tier[i])) {
                return i;
            }
        }
        return -1;
    }
}
