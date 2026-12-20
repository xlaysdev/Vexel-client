package dev.xlays.vexel.module;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ModuleSystemTest {
    private static final class TestModule extends Module {
        final NumberSetting amount = add(new NumberSetting("Amount", 2.0, 1.0, 5.0));
        final BoolSetting flag = add(new BoolSetting("Some Flag", false));
        int enables;
        int disables;

        TestModule(String name, boolean hold) {
            super(name, "test", Category.MOVEMENT, false, hold);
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
    void toggleKeyFlipsAndHoldKeyFollowsPress() {
        ModuleManager manager = new ModuleManager();
        TestModule toggle = new TestModule("Toggle", false);
        TestModule hold = new TestModule("Hold", true);
        toggle.setKeyCode(70);
        hold.setKeyCode(71);
        manager.register(toggle);
        manager.register(hold);

        assertTrue(manager.handleKey(70, true));
        assertTrue(toggle.isEnabled());
        assertFalse(manager.handleKey(70, false), "releasing a toggle key reacts to nothing");
        assertTrue(toggle.isEnabled(), "release must not toggle a toggle module");
        manager.handleKey(70, true);
        assertFalse(toggle.isEnabled());

        manager.handleKey(71, true);
        assertTrue(hold.isEnabled());
        manager.handleKey(71, false);
        assertFalse(hold.isEnabled());
        assertEquals(1, hold.enables);
        assertEquals(1, hold.disables);
        assertFalse(manager.handleKey(Module.NO_KEY, true));
    }

    @Test
    void duplicateNamesAreRejected() {
        ModuleManager manager = new ModuleManager();
        manager.register(new TestModule("Same", false));
        assertThrows(IllegalArgumentException.class, () -> manager.register(new TestModule("same", false)));
    }

    @Test
    void configRoundTrip(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("nested/vexel.properties");

        ModuleManager first = new ModuleManager();
        TestModule a = new TestModule("Alpha Mod", false);
        TestModule h = new TestModule("Held", true);
        first.register(a);
        first.register(h);
        a.setEnabled(true);
        a.setKeyCode(82);
        a.amount.set(4.25);
        a.flag.set(true);
        h.setEnabled(true);
        ConfigStore.save(first, file);

        ModuleManager second = new ModuleManager();
        TestModule a2 = new TestModule("Alpha Mod", false);
        TestModule h2 = new TestModule("Held", true);
        second.register(a2);
        second.register(h2);
        ConfigStore.load(second, file);

        assertTrue(a2.isEnabled());
        assertEquals(82, a2.keyCode());
        assertEquals(4.25, a2.amount.get());
        assertTrue(a2.flag.get());
        assertFalse(h2.isEnabled(), "hold modules never start enabled");
    }

    @Test
    void loadIgnoresMissingFileAndGarbage(@TempDir Path dir) throws IOException {
        ModuleManager manager = new ModuleManager();
        TestModule a = new TestModule("Alpha", false);
        manager.register(a);
        ConfigStore.load(manager, dir.resolve("missing.properties"));

        Path bad = dir.resolve("bad.properties");
        Files.writeString(bad, "alpha.key=abc\nalpha.setting.amount=zzz\nunknown.enabled=true\n");
        ConfigStore.load(manager, bad);
        assertEquals(Module.NO_KEY, a.keyCode());
        assertEquals(2.0, a.amount.get());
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
}
