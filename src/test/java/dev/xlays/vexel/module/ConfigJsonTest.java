package dev.xlays.vexel.module;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ConfigJsonTest {
    static final class Mod extends Module {
        final NumberSetting amount = add(new NumberSetting("Amount", 2.0, 0.0, 10.0));
        final BoolSetting flag = add(new BoolSetting("Flag", false));
        final ModeSetting mode = add(new ModeSetting("Mode", "A", "A", "B", "C"));
        final TextSetting text = add(new TextSetting("Text", "hi"));

        Mod(String name) {
            super(name, "test", Category.MISC, false);
        }
    }

    @Test
    void jsonRoundTripsNestedValues() throws Json.JsonException {
        String text = "{\"a\": [1, 2.5, true, null, \"x\\n\\u0041\"], \"b\": {\"c\": {}}}";
        Object parsed = Json.parse(text);
        Object again = Json.parse(Json.write(parsed));
        assertEquals(parsed, again);
        assertEquals("x\nA", ((List<?>) ((Map<?, ?>) parsed).get("a")).get(4));
    }

    @Test
    void jsonRejectsBrokenInput() {
        for (String bad : new String[] {"", "{", "{\"a\":}", "[1,]", "{\"a\":1} x", "\"open", "nul", "{1:2}"}) {
            assertThrows(Json.JsonException.class, () -> Json.parse(bad), bad);
        }
        assertThrows(Json.JsonException.class, () -> Json.parse("[".repeat(100)));
    }

    @Test
    void configKeepsEnabledKeybindAndEverySettingType(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("c/vexel.json");
        Mod a = new Mod("Alpha Mod");
        a.setEnabled(true);
        a.setKeybind(70);
        a.amount.set(7.5);
        a.flag.set(true);
        a.mode.setIndex(2);
        a.text.set("with \"quotes\" and \\ slashes");
        ConfigStore.save(file, List.of(a), List.of());

        Mod b = new Mod("Alpha Mod");
        assertEquals(ConfigStore.Result.LOADED, ConfigStore.load(file, List.of(b), List.of()));
        assertTrue(b.isEnabled());
        assertEquals(70, b.keybind());
        assertEquals(7.5, b.amount.get());
        assertTrue(b.flag.get());
        assertEquals("C", b.mode.get());
        assertEquals("with \"quotes\" and \\ slashes", b.text.get());
    }

    @Test
    void missingFileReportsMissing(@TempDir Path dir) throws IOException {
        assertEquals(ConfigStore.Result.MISSING,
                ConfigStore.load(dir.resolve("nope.json"), List.of(new Mod("A")), List.of()));
    }

    @Test
    void corruptFileFallsBackToBackup(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("vexel.json");
        Mod a = new Mod("Alpha");
        a.amount.set(9.0);
        ConfigStore.save(file, List.of(a), List.of());
        a.amount.set(1.0);
        ConfigStore.save(file, List.of(a), List.of());
        Files.writeString(file, "{ this is not json");

        Mod b = new Mod("Alpha");
        assertEquals(ConfigStore.Result.RESTORED_FROM_BACKUP, ConfigStore.load(file, List.of(b), List.of()));
        assertEquals(9.0, b.amount.get());
        try (var files = Files.list(dir)) {
            assertTrue(files.anyMatch(p -> p.getFileName().toString().contains(".corrupt-")));
        }
    }

    @Test
    void corruptFileWithoutBackupKeepsDefaults(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("vexel.json");
        Files.writeString(file, "garbage");
        Mod a = new Mod("Alpha");
        assertEquals(ConfigStore.Result.CORRUPT, ConfigStore.load(file, List.of(a), List.of()));
        assertEquals(2.0, a.amount.get());
        assertFalse(a.isEnabled());
    }

    @Test
    void badValuesAndKeysAreSkipped() throws Exception {
        Mod a = new Mod("Alpha");
        ConfigStore.applyJson("{\"modules\":{\"alpha\":{\"enabled\":\"yes\",\"key\":9999,"
                + "\"settings\":{\"amount\":\"abc\",\"mode\":\"Z\",\"flag\":7}},\"ghost\":{}}}",
                List.of(a), List.of());
        assertEquals(2.0, a.amount.get());
        assertEquals("A", a.mode.get());
        assertEquals(-1, a.keybind());
        assertFalse(a.isEnabled());
    }

    @Test
    void profilesSaveLoadSwitchAndDelete(@TempDir Path dir) throws Exception {
        Mod a = new Mod("Alpha");
        ProfileManager profiles = new ProfileManager(dir, List.of(a), List.of());
        a.amount.set(3.0);
        profiles.save("pvp");
        a.amount.set(8.0);
        profiles.save("build");
        assertEquals(List.of("build", "pvp"), profiles.list());
        assertEquals("build", profiles.active());

        assertEquals(ConfigStore.Result.LOADED, profiles.load("pvp"));
        assertEquals(3.0, a.amount.get());

        ProfileManager again = new ProfileManager(dir, List.of(a), List.of());
        again.readActive();
        assertEquals("pvp", again.active());

        assertTrue(profiles.delete("build"));
        assertEquals(List.of("pvp"), profiles.list());
    }

    @Test
    void profileNamesCannotEscapeTheFolder(@TempDir Path dir) {
        ProfileManager profiles = new ProfileManager(dir, List.of(), List.of());
        for (String bad : new String[] {"../x", "a/b", "", "a b", "x".repeat(33), "..", "c:\\d"}) {
            assertFalse(ProfileManager.isValidName(bad), bad);
            assertThrows(IllegalArgumentException.class, () -> profiles.save(bad), bad);
        }
    }

    @Test
    void importValidatesBeforeApplying(@TempDir Path dir) throws Exception {
        Mod a = new Mod("Alpha");
        ProfileManager profiles = new ProfileManager(dir, List.of(a), List.of());
        assertThrows(Json.JsonException.class, () -> profiles.importAs("bad", "not json"));
        assertTrue(profiles.list().isEmpty());

        Mod source = new Mod("Alpha");
        source.amount.set(6.0);
        source.setEnabled(true);
        String exported = ConfigStore.toJson(List.of(source), List.of());
        profiles.importAs("shared", exported);
        assertEquals(6.0, a.amount.get());
        assertTrue(a.isEnabled());
        assertEquals(List.of("shared"), profiles.list());
    }

    @Test
    void modeSettingCyclesAndIgnoresUnknownText() {
        ModeSetting mode = new ModeSetting("Mode", "A", "A", "B", "C");
        mode.cycle(-1);
        assertEquals("C", mode.get());
        mode.cycle(2);
        assertEquals("B", mode.get());
        mode.load("nonsense");
        assertEquals("B", mode.get());
        mode.load(" c ");
        assertEquals("C", mode.get());
        assertThrows(IllegalArgumentException.class, () -> new ModeSetting("M", "X", "A"));
    }

    @Test
    void reservedKeysAreNeverLoadedAsKeybinds() throws Exception {
        Mod a = new Mod("Alpha");
        ConfigStore.applyJson("{\"modules\":{\"alpha\":{\"key\":292}}}", List.of(a), List.of());
        assertEquals(-1, a.keybind());
        assertTrue(KeyNames.isReserved(292) && KeyNames.isReserved(344) && KeyNames.isReserved(256));
        assertFalse(KeyNames.isReserved(70));
    }

    @Test
    void unknownKeyNeverFiresUnboundModules() {
        assertFalse(KeyNames.fires(-1, -1), "an unknown key (-1) must not match every unbound module");
        assertFalse(KeyNames.fires(-1, 70));
        assertFalse(KeyNames.fires(70, -1));
        assertFalse(KeyNames.fires(292, 292));
        assertTrue(KeyNames.fires(70, 70));
    }

    @Test
    void sellRulesSkipToolsEnchantedAndKeptItems() {
        assertTrue(SellRules.shouldSell("cobblestone", false, false, "cooked_beef"));
        assertTrue(SellRules.shouldSell("diamond", false, false, "cooked_beef"));
        assertFalse(SellRules.shouldSell("cooked_beef", false, false, "cooked_beef"));
        assertFalse(SellRules.shouldSell("cooked_beef", false, false, "Minecraft:Cooked_Beef, apple"));
        assertFalse(SellRules.shouldSell("diamond_sword", true, false, ""));
        assertFalse(SellRules.shouldSell("book", false, true, ""));
        assertTrue(SellRules.shouldSell("cooked_porkchop", false, false, "cooked_beef"));
        assertEquals("sellgui", SellRules.commandText(" /sellgui "));
        assertEquals("", SellRules.commandText("//"));
    }

    @Test
    void blockListTogglesNormalizesAndKeepsOldFormat() throws Exception {
        BlockListSetting list = new BlockListSetting("Blocks", "diamond_ore, minecraft:Gold_Ore,,");
        assertEquals(2, list.size());
        assertTrue(list.contains("minecraft:diamond_ore") && list.contains("gold_ore"));
        int v = list.version();
        list.toggle("minecraft:gold_ore");
        assertFalse(list.contains("gold_ore"));
        assertTrue(list.version() > v);
        int same = list.version();
        list.set("minecraft:gold_ore", false);
        assertEquals(same, list.version(), "no change, no version bump");
        list.set("emerald_ore", true);
        assertEquals("minecraft:diamond_ore,minecraft:emerald_ore", list.serialize());
        BlockListSetting other = new BlockListSetting("Blocks", "");
        other.load(list.serialize());
        assertEquals(list.ids(), other.ids());
        list.clear();
        assertEquals(0, list.size());
    }

    @Test
    void aimMathMatchesMinecraftAngles() {
        assertEquals(0.0f, AimMath.yawTo(0, 5), 0.001f);
        assertEquals(-90.0f, AimMath.yawTo(5, 0), 0.001f);
        assertEquals(90.0f, AimMath.yawTo(-5, 0), 0.001f);
        assertEquals(90.0f, AimMath.pitchTo(0, -5, 0), 0.001f);
        assertEquals(-45.0f, AimMath.pitchTo(3, 3, 0), 0.001f);
        assertEquals(20.0f, AimMath.delta(170, -170), 0.001f);
        assertEquals(-20.0f, AimMath.delta(-170, 170), 0.001f);
        assertEquals(10.0f, AimMath.step(0, 90, 10), 0.001f);
        assertEquals(-175.0f, AimMath.step(-170, 180, 5), 0.001f);
        assertEquals(30.0f, AimMath.step(28, 30, 10), 0.001f);
        assertEquals(0.0, AimMath.leadTicks(0, 1, 10), 0.001);
        assertEquals(10.0, AimMath.leadTicks(1000, 1, 10), 0.001);
    }
}
