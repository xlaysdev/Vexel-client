package dev.xlays.vexel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class VexelInfoTest {
    @Test
    void bannerContainsNameVersionAndMinecraftVersion() {
        assertEquals("Vexel 1.0.0 (Minecraft 1.21.11)", VexelInfo.banner("Vexel", "1.0.0", "1.21.11"));
    }

    @Test
    void bannerRejectsBlankValues() {
        assertThrows(IllegalArgumentException.class, () -> VexelInfo.banner(" ", "1.0.0", "1.21.11"));
        assertThrows(IllegalArgumentException.class, () -> VexelInfo.banner("Vexel", "", "1.21.11"));
    }

    @Test
    void bannerRejectsNull() {
        assertThrows(NullPointerException.class, () -> VexelInfo.banner("Vexel", null, "1.21.11"));
    }
}
