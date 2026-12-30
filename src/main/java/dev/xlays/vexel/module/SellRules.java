package dev.xlays.vexel.module;

import java.util.Locale;

/** Decides which items AutoSell may put into a sell screen. Pure, so it can be tested without the game. */
public final class SellRules {
    private SellRules() {
    }

    /**
     * @param itemPath  item id without namespace, for example {@code cooked_beef}
     * @param damageable true for tools, weapons, armor, bows, shields, elytra and anything with durability
     * @param enchanted  true if the stack carries enchantments
     * @param keepList   comma-separated item ids that are never sold ({@code cooked_beef} or {@code minecraft:cooked_beef})
     */
    public static boolean shouldSell(String itemPath, boolean damageable, boolean enchanted, String keepList) {
        if (damageable || enchanted) {
            return false;
        }
        return !isKept(itemPath, keepList);
    }

    public static boolean isKept(String itemPath, String keepList) {
        if (keepList == null) {
            return false;
        }
        String path = itemPath.toLowerCase(Locale.ROOT);
        for (String entry : keepList.split(",")) {
            String e = entry.trim().toLowerCase(Locale.ROOT);
            if (e.startsWith("minecraft:")) {
                e = e.substring(10);
            }
            if (!e.isEmpty() && e.equals(path)) {
                return true;
            }
        }
        return false;
    }

    /** Command text without the leading slash, trimmed; empty if there is nothing to send. */
    public static String commandText(String raw) {
        String text = raw == null ? "" : raw.trim();
        while (text.startsWith("/")) {
            text = text.substring(1).trim();
        }
        return text;
    }
}
