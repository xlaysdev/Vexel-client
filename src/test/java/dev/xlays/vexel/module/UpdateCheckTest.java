package dev.xlays.vexel.module;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class UpdateCheckTest {
    private static final String RELEASE = """
            {"tag_name":"latest","assets":[
              {"name":"vexel-1.0.0-build.38.jar","size":1234,"browser_download_url":"https://github.com/x/y/releases/download/latest/vexel-1.0.0-build.38.jar"},
              {"name":"vexel-1.0.0-build.40-sources.jar","size":9,"browser_download_url":"https://github.com/x/y/s.jar"},
              {"name":"notes.txt","size":3,"browser_download_url":"https://github.com/x/y/a.txt"},
              {"name":"vexel-1.0.0-build.40.jar","size":2222,"browser_download_url":"https://github.com/x/y/releases/download/latest/vexel-1.0.0-build.40.jar"}
            ]}
            """;

    @Test
    void buildNumberIsReadFromCiVersionsOnly() {
        assertEquals(38, UpdateCheck.buildNumber("1.0.0-build.38"));
        assertEquals(7, UpdateCheck.buildNumber("vexel-1.0.0-build.7"));
        assertEquals(-1, UpdateCheck.buildNumber("1.0.0-beta.1"));
        assertEquals(-1, UpdateCheck.buildNumber("1.0.0-build."));
        assertEquals(-1, UpdateCheck.buildNumber(null));
    }

    @Test
    void parsePicksHighestBuildJarAndIgnoresOtherAssets() {
        UpdateCheck.Remote remote = UpdateCheck.parseRelease(RELEASE).orElseThrow();
        assertEquals("vexel-1.0.0-build.40.jar", remote.jarName());
        assertEquals(40, remote.build());
        assertEquals(2222L, remote.size());
    }

    @Test
    void parseRejectsGarbageAndUnsafeAssets() {
        assertEquals(Optional.empty(), UpdateCheck.parseRelease("not json"));
        assertEquals(Optional.empty(), UpdateCheck.parseRelease("{\"assets\":[]}"));
        String unsafe = "{\"assets\":[{\"name\":\"vexel-../x-build.9.jar\",\"browser_download_url\":\"https://a/b\"},"
                + "{\"name\":\"vexel-1.0.0-build.9.jar\",\"browser_download_url\":\"http://a/b\"}]}";
        assertEquals(Optional.empty(), UpdateCheck.parseRelease(unsafe));
    }

    @Test
    void newerOnlyWhenBothAreCiBuildsAndRemoteIsHigher() {
        UpdateCheck.Remote remote = UpdateCheck.parseRelease(RELEASE).orElseThrow();
        assertTrue(UpdateCheck.isNewer("1.0.0-build.38", remote));
        assertFalse(UpdateCheck.isNewer("1.0.0-build.40", remote));
        assertFalse(UpdateCheck.isNewer("1.0.0-build.41", remote));
        assertFalse(UpdateCheck.isNewer("1.0.0-beta.1", remote));
        assertFalse(UpdateCheck.isNewer("1.0.0-build.1", null));
    }

    @Test
    void jarMagicAndQuoting() {
        assertTrue(UpdateCheck.looksLikeJar(new byte[] {'P', 'K', 3, 4}));
        assertFalse(UpdateCheck.looksLikeJar(new byte[] {'<', 'h', 't', 'm'}));
        assertEquals("'it'\\''s'", UpdateCheck.shQuote("it's"));
        assertEquals("\"100%%\"", UpdateCheck.batQuote("100%"));
    }

    @Test
    void scriptsWaitForExitThenSwapThenRelaunch() {
        String sh = UpdateCheck.unixScript(42, List.of("/m/vexel-1.jar"), "/m/.u/vexel-2.jar", "/m/vexel-2.jar", "/g",
                List.of("/j/java", "-jar", "x"));
        assertTrue(sh.indexOf("kill -0 42") < sh.indexOf("rm -f '/m/vexel-1.jar'"));
        assertTrue(sh.indexOf("rm -f") < sh.indexOf("mv -f"));
        assertTrue(sh.contains("nohup '/j/java' '-jar' 'x'"));
        String bat = UpdateCheck.windowsScript(42, List.of("C:\\m\\vexel-1.jar"), "C:\\m\\.u\\vexel-2.jar",
                "C:\\m\\vexel-2.jar", "C:\\g", List.of());
        assertTrue(bat.contains("PID eq 42"));
        assertTrue(bat.indexOf("del /f /q") < bat.indexOf("move /y"));
        assertFalse(bat.contains("start \"\""));
    }
}
