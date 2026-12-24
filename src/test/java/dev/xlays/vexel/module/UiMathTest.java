package dev.xlays.vexel.module;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class UiMathTest {
    @Test
    void themeGradientStartsAtFirstColorAndIsOpaque() {
        assertEquals(0xFF55FFFF, ThemeColors.VEXEL.color(0.0, 0));
        for (ThemeColors theme : ThemeColors.values()) {
            for (double t = -0.5; t <= 1.5; t += 0.1) {
                assertEquals(0xFF, theme.color(t, 12345) >>> 24, theme.label());
            }
        }
        assertEquals(ThemeColors.RAINBOW, ThemeColors.byLabel("Rainbow"));
        assertEquals(ThemeColors.VEXEL, ThemeColors.byLabel("nonsense"));
    }

    @Test
    void rainbowMovesWithTime() {
        assertNotEquals(ThemeColors.RAINBOW.color(0.3, 0), ThemeColors.RAINBOW.color(0.3, 2000));
    }

    @Test
    void lerpAndAlpha() {
        assertEquals(0xFF808080, ThemeColors.lerp(0xFF000000, 0xFFFFFFFF, 0.5) & 0xFF808080);
        assertEquals(0x80FFFFFF, ThemeColors.withAlpha(0xFFFFFFFF, 0.5));
        assertEquals(0x00123456, ThemeColors.withAlpha(0xFF123456, -3));
    }

    @Test
    void approachConvergesWithoutOvershoot() {
        float v = 0;
        for (int i = 0; i < 200; i++) {
            float next = Anim.approach(v, 1.0f, 10.0f, 0.016f);
            assertTrue(next >= v && next <= 1.0f);
            v = next;
        }
        assertEquals(1.0f, v);
        assertEquals(5.0f, Anim.approach(Float.NaN, 5.0f, 10.0f, 0.016f));
        assertEquals(0.0f, Anim.easeInOut(-1.0f));
        assertEquals(1.0f, Anim.easeOut(2.0f));
    }

    @Test
    void keyNames() {
        assertEquals("None", KeyNames.name(-1));
        assertEquals("R", KeyNames.name(82));
        assertEquals("F5", KeyNames.name(294));
        assertEquals("R Shift", KeyNames.name(344));
        assertEquals("Key 999", KeyNames.name(999));
    }

    @Test
    void clickCounterUsesSlidingWindow() {
        ClickCounter counter = new ClickCounter();
        for (int i = 0; i < 5; i++) {
            counter.record(1000 + i * 100);
        }
        assertEquals(5, counter.perSecond(1500));
        assertEquals(3, counter.perSecond(2250));
        assertEquals(0, counter.perSecond(5000));
        for (int i = 0; i < 1000; i++) {
            counter.record(9000);
        }
        assertEquals(128, counter.perSecond(9000));
    }

    @Test
    void sortPlanSortsAndLeavesEmptiesLast() {
        List<String> keys = new ArrayList<>(Arrays.asList(
                SortPlan.key("minecraft:stone", 10), null, SortPlan.key("minecraft:apple", 3),
                SortPlan.key("minecraft:stone", 64), "", SortPlan.key("minecraft:apple", 1)));
        for (int[] swap : SortPlan.swaps(keys)) {
            String tmp = keys.get(swap[0]);
            keys.set(swap[0], keys.get(swap[1]));
            keys.set(swap[1], tmp);
        }
        assertTrue(SortPlan.isSorted(keys));
        assertEquals(SortPlan.key("minecraft:apple", 3), keys.get(0));
        assertEquals(SortPlan.key("minecraft:stone", 64), keys.get(2));
        assertTrue(keys.get(4) == null || keys.get(4).isEmpty());
        assertTrue(SortPlan.swaps(keys).isEmpty());
    }

    @Test
    void sortPlanUsesFewSwaps() {
        List<String> keys = new ArrayList<>();
        for (int i = 0; i < 27; i++) {
            keys.add(SortPlan.key("minecraft:item_" + (26 - i), 1));
        }
        assertTrue(SortPlan.swaps(keys).size() <= 26);
        assertFalse(SortPlan.isSorted(keys));
    }

    @Test
    void toolRankKindAndMaterial() {
        assertEquals(ToolRank.Kind.SWORD, ToolRank.kind("diamond_sword"));
        assertEquals(ToolRank.Kind.AXE, ToolRank.kind("iron_axe"));
        assertEquals(ToolRank.Kind.NONE, ToolRank.kind("stick"));
        assertTrue(ToolRank.material("netherite_pickaxe") > ToolRank.material("diamond_pickaxe"));
        assertTrue(ToolRank.material("copper_axe") > ToolRank.material("stone_axe"));
        assertTrue(ToolRank.material("iron_axe") > ToolRank.material("copper_axe"));
        assertEquals(0, ToolRank.material("mace"));
    }

    @Test
    void guiStateClampsAndSurvivesBadFiles(@TempDir Path dir) throws IOException {
        GuiState state = new GuiState();
        state.x = 5000;
        state.y = -3;
        state.width = 10;
        state.height = 99999;
        state.clamp(800, 450);
        assertEquals(GuiState.MIN_WIDTH, state.width);
        assertEquals(442, state.height);
        assertTrue(state.x + state.width <= 800 && state.x >= 0);
        assertTrue(state.y >= 0 && state.y + state.height <= 450);

        Path file = dir.resolve("gui.json");
        state.tab = "Combat";
        state.save(file);
        assertEquals("Combat", GuiState.load(file).tab);
        Files.writeString(file, "{{{");
        assertEquals(520, GuiState.load(file).width);
        assertEquals(520, GuiState.load(dir.resolve("missing.json")).width);
    }
}
