package dev.xlays.vexel.module;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ModuleProfilerTest {
    @Test
    void smoothsAndSortsByTotalCost() {
        ModuleProfiler.setEnabled(true);
        ModuleProfiler.record("Cheap", false, 100_000);
        ModuleProfiler.record("Heavy", true, 4_000_000);
        ModuleProfiler.record("Heavy", true, 2_000_000);
        var top = ModuleProfiler.top(5);
        assertEquals("Heavy", top.get(0).name());
        assertEquals(3.9, top.get(0).renderMs(), 0.001);
        assertEquals(0.1, top.get(1).tickMs(), 0.001);
        assertEquals(1, ModuleProfiler.top(1).size());
        ModuleProfiler.setEnabled(false);
        assertTrue(ModuleProfiler.top(5).isEmpty());
    }
}
