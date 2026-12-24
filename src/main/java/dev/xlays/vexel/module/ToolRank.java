package dev.xlays.vexel.module;

/** Ranks tools and weapons by material from the item id, so a hotbar can keep the best one. */
public final class ToolRank {
    public enum Kind { SWORD, PICKAXE, AXE, SHOVEL, NONE }

    private ToolRank() {
    }

    /** Kind of tool for an item id path such as {@code diamond_sword}. */
    public static Kind kind(String path) {
        if (path.endsWith("_sword")) {
            return Kind.SWORD;
        }
        if (path.endsWith("_pickaxe")) {
            return Kind.PICKAXE;
        }
        if (path.endsWith("_axe")) {
            return Kind.AXE;
        }
        if (path.endsWith("_shovel")) {
            return Kind.SHOVEL;
        }
        return Kind.NONE;
    }

    /** Material rank, higher is better. 0 if the material is not recognised. */
    public static int material(String path) {
        if (path.startsWith("netherite_")) {
            return 7;
        }
        if (path.startsWith("diamond_")) {
            return 6;
        }
        if (path.startsWith("iron_")) {
            return 5;
        }
        if (path.startsWith("copper_")) {
            return 4;
        }
        if (path.startsWith("stone_")) {
            return 3;
        }
        if (path.startsWith("golden_")) {
            return 2;
        }
        if (path.startsWith("wooden_")) {
            return 1;
        }
        return 0;
    }
}
