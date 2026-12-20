package dev.xlays.vexel.module;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ModuleSystemTest {
    private static final class TestModule extends Module {
        final NumberSetting amount = add(new NumberSetting("Amount", 2.0, 1.0, 5.0));
        final BoolSetting flag = add(new BoolSetting("Some Flag", false));
        int enables;
        int disables;

        TestModule(String name) {
            super(name, "test", Category.MOVEMENT, false);
        }

        @Override
        protected void onEnable() {
            enables++;
        }

        @Override
        protected void onDisable() {
            disables++;
        }
    }

    private static final class TestHud implements Configurable {
        private boolean enabled;

        @Override
        public String name() {
            return "Hud Thing";
        }

        @Override
        public boolean isEnabled() {
            return enabled;
        }

        @Override
        public void setEnabled(boolean value) {
            enabled = value;
        }

        @Override
        public List<Setting> settings() {
            return List.of();
        }
    }

    @Test
    void numberSettingClampsAndRejectsNonFinite() {
        NumberSetting s = new NumberSetting("x", 3.0, 1.0, 5.0);
        assertTrue(s.set(99));
        assertEquals(5.0, s.get());
        assertFalse(s.set(Double.NaN));
        assertEquals(5.0, s.get());
        s.load("not a number");
        assertEquals(5.0, s.get());
        s.load("-4");
        assertEquals(1.0, s.get());
    }

    @Test
    void enableAndDisableHooksFireOnceAndListenersAreNotified() {
        ModuleManager manager = new ModuleManager();
        TestModule module = new TestModule("Thing");
        List<String> seen = new ArrayList<>();
        manager.addToggleListener(m -> seen.add(m.name() + ":" + m.isEnabled()));
        manager.register(module);

        module.setEnabled(true);
        module.setEnabled(true);
        module.toggle();

        assertEquals(1, module.enables);
        assertEquals(1, module.disables);
        assertEquals(List.of("Thing:true", "Thing:false"), seen);
    }

    @Test
    void duplicateNamesAreRejected() {
        ModuleManager manager = new ModuleManager();
        manager.register(new TestModule("Same"));
        assertThrows(IllegalArgumentException.class, () -> manager.register(new TestModule("same")));
    }

    @Test
    void configRoundTripCoversModulesAndHud(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("nested/vexel.properties");

        TestModule a = new TestModule("Alpha Mod");
        TestHud h = new TestHud();
        a.setEnabled(true);
        a.amount.set(4.25);
        a.flag.set(true);
        h.setEnabled(true);
        ConfigStore.save(file, List.of(a), List.of(h));

        TestModule a2 = new TestModule("Alpha Mod");
        TestHud h2 = new TestHud();
        ConfigStore.load(file, List.of(a2), List.of(h2));

        assertTrue(a2.isEnabled());
        assertEquals(4.25, a2.amount.get());
        assertTrue(a2.flag.get());
        assertTrue(h2.isEnabled());
    }

    @Test
    void loadIgnoresMissingFileAndGarbage(@TempDir Path dir) throws IOException {
        TestModule a = new TestModule("Alpha");
        ConfigStore.load(dir.resolve("missing.properties"), List.of(a), List.of());

        Path bad = dir.resolve("bad.properties");
        Files.writeString(bad, "module.alpha.setting.amount=zzz\nmodule.unknown.enabled=true\n");
        ConfigStore.load(bad, List.of(a), List.of());
        assertEquals(2.0, a.amount.get());
        assertFalse(a.isEnabled());
    }

    @Test
    void directionMatchesMinecraftAxes() {
        double[] south = MoveMath.direction(1, 0, 0);
        assertEquals(0.0, south[0], 1e-9);
        assertEquals(1.0, south[1], 1e-9);
        double[] west = MoveMath.direction(1, 0, 90);
        assertEquals(-1.0, west[0], 1e-9);
        assertEquals(0.0, west[1], 1e-9);
        double[] left = MoveMath.direction(0, 1, 0);
        assertEquals(1.0, left[0], 1e-9);
        double diagonal = Math.hypot(MoveMath.direction(1, 1, 0)[0], MoveMath.direction(1, 1, 0)[1]);
        assertEquals(1.0, diagonal, 1e-9);
        assertEquals(0.0, MoveMath.direction(0, 0, 45)[0]);
        assertEquals(0.0, MoveMath.direction(Double.NaN, 1, 0)[1]);
    }

    @Test
    void compassFollowsMinecraftYaw() {
        assertEquals("South", Compass.direction(0));
        assertEquals("West", Compass.direction(90));
        assertEquals("North", Compass.direction(180));
        assertEquals("East", Compass.direction(-90));
        assertEquals("East", Compass.direction(270));
        assertEquals("North-East", Compass.direction(-135));
        assertEquals("South", Compass.direction(360));
        assertEquals("Unknown", Compass.direction(Double.NaN));
    }
}
