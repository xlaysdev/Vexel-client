package dev.xlays.vexel.module;

/**
 * Slot numbers of the vanilla player inventory menu (container id 0).
 * Menu slots: 0 crafting result, 1-4 crafting grid, 5-8 armor (head, chest, legs, feet),
 * 9-35 main inventory, 36-44 hotbar, 45 offhand.
 * Inventory indexes (what {@code Inventory.getItem} takes): 0-8 hotbar, 9-35 main inventory.
 */
public final class InventoryLayout {
    public static final int ARMOR_FIRST_MENU_SLOT = 5;
    public static final int HOTBAR_FIRST_MENU_SLOT = 36;
    public static final int OFFHAND_MENU_SLOT = 45;

    private InventoryLayout() {
    }

    public static int menuSlot(int inventoryIndex) {
        if (inventoryIndex < 0 || inventoryIndex > 35) {
            throw new IllegalArgumentException("inventory index out of range: " + inventoryIndex);
        }
        return inventoryIndex < 9 ? HOTBAR_FIRST_MENU_SLOT + inventoryIndex : inventoryIndex;
    }

    /** Menu slot of an armor piece: 0 head, 1 chest, 2 legs, 3 feet. */
    public static int armorMenuSlot(int part) {
        if (part < 0 || part > 3) {
            throw new IllegalArgumentException("armor part out of range: " + part);
        }
        return ARMOR_FIRST_MENU_SLOT + part;
    }
}
