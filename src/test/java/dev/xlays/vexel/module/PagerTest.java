package dev.xlays.vexel.module;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class PagerTest {
    @Test
    void perPageUsesWholeRowsAndAtLeastOne() {
        assertEquals(16, Pager.perPage(182, 22, 2));
        assertEquals(8, Pager.perPage(182, 22, 1));
        assertEquals(2, Pager.perPage(5, 22, 2), "too short for a row still shows one row");
        assertEquals(1, Pager.perPage(100, 0, 2));
        assertEquals(1, Pager.perPage(100, 22, 0));
    }

    @Test
    void pageCountRoundsUpAndEmptyListHasOnePage() {
        assertEquals(1, Pager.pageCount(0, 16));
        assertEquals(1, Pager.pageCount(16, 16));
        assertEquals(2, Pager.pageCount(17, 16));
        assertEquals(3, Pager.pageCount(33, 16));
    }

    @Test
    void clampKeepsPageInRange() {
        assertEquals(0, Pager.clamp(-3, 40, 16));
        assertEquals(2, Pager.clamp(9, 40, 16));
        assertEquals(0, Pager.clamp(5, 0, 16));
    }

    @Test
    void sliceBoundsCoverEveryItemExactlyOnce() {
        int total = 37;
        int perPage = 16;
        int seen = 0;
        for (int page = 0; page < Pager.pageCount(total, perPage); page++) {
            int from = Pager.start(page, perPage);
            int to = Pager.end(page, perPage, total);
            assertEquals(seen, from);
            seen = to;
        }
        assertEquals(total, seen);
    }

    @Test
    void inventoryLayoutMapsHotbarAndMainSlots() {
        assertEquals(36, InventoryLayout.menuSlot(0));
        assertEquals(44, InventoryLayout.menuSlot(8));
        assertEquals(9, InventoryLayout.menuSlot(9));
        assertEquals(35, InventoryLayout.menuSlot(35));
        assertEquals(5, InventoryLayout.armorMenuSlot(0));
        assertEquals(8, InventoryLayout.armorMenuSlot(3));
        assertThrows(IllegalArgumentException.class, () -> InventoryLayout.menuSlot(36));
        assertThrows(IllegalArgumentException.class, () -> InventoryLayout.armorMenuSlot(4));
    }

    @Test
    void numberSettingFractionRoundTrips() {
        NumberSetting s = new NumberSetting("x", 5, 0, 10);
        assertEquals(0.5, s.fraction(), 1e-9);
        s.setFraction(0.25);
        assertEquals(2.5, s.get(), 1e-9);
        s.setFraction(7);
        assertEquals(10.0, s.get(), 1e-9);
        s.setFraction(Double.NaN);
        assertEquals(10.0, s.get(), 1e-9);
        assertEquals("10.00", s.display());
        assertEquals("64", new NumberSetting("big", 64, 8, 256).display());
    }
}
