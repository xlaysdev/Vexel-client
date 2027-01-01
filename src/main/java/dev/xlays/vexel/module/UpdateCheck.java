package dev.xlays.vexel.module;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Pure update logic: version comparison, release JSON parsing and the swap scripts. No Minecraft types. */
public final class UpdateCheck {
    private UpdateCheck() {
    }

    /** A downloadable jar published on the rolling "latest" release. */
    public record Remote(String jarName, String url, long size, int build) {
    }

    /** The CI build number in a version such as {@code 1.0.0-build.38}, or -1 when there is none (tagged releases). */
    public static int buildNumber(String version) {
        if (version == null) {
            return -1;
        }
        int at = version.lastIndexOf("build.");
        if (at < 0) {
            return -1;
        }
        int end = at + 6;
        int start = end;
        while (end < version.length() && Character.isDigit(version.charAt(end))) {
            end++;
        }
        if (end == start || end - start > 9) {
            return -1;
        }
        return Integer.parseInt(version.substring(start, end));
    }

    /** True only when both sides are CI builds and the remote one is strictly newer. */
    public static boolean isNewer(String currentVersion, Remote remote) {
        int current = buildNumber(currentVersion);
        return remote != null && current >= 0 && remote.build() > current;
    }

    /** Picks the mod jar out of a GitHub "release" JSON document. Empty when nothing usable is in it. */
    public static Optional<Remote> parseRelease(String json) {
        Object root;
        try {
            root = Json.parse(json);
        } catch (Json.JsonException e) {
            return Optional.empty();
        }
        if (!(root instanceof Map<?, ?> release) || !(release.get("assets") instanceof List<?> assets)) {
            return Optional.empty();
        }
        Remote best = null;
        for (Object item : assets) {
            if (!(item instanceof Map<?, ?> asset) || !(asset.get("name") instanceof String name)
                    || !(asset.get("browser_download_url") instanceof String url)) {
                continue;
            }
            if (!name.startsWith("vexel-") || !name.endsWith(".jar") || name.endsWith("-sources.jar")
                    || name.endsWith("-javadoc.jar") || name.contains("/") || name.contains("\\")
                    || name.contains("..") || !url.startsWith("https://")) {
                continue;
            }
            int build = buildNumber(name.substring(0, name.length() - 4));
            if (build < 0) {
                continue;
            }
            long size = asset.get("size") instanceof Number n ? n.longValue() : -1L;
            if (best == null || build > best.build()) {
                best = new Remote(name, url, size, build);
            }
        }
        return Optional.ofNullable(best);
    }

    /** A plain zip/jar starts with the bytes "PK". */
    public static boolean looksLikeJar(byte[] head) {
        return head != null && head.length >= 4 && head[0] == 'P' && head[1] == 'K';
    }

    /** Quotes a value for a POSIX shell. */
    public static String shQuote(String value) {
        return "'" + value.replace("'", "'\\''") + "'";
    }

    /** Quotes a value for a Windows batch file. */
    public static String batQuote(String value) {
        return "\"" + value.replace("%", "%%").replace("\"", "\\\"") + "\"";
    }

    /**
     * Shell script that waits for the game process to exit, removes the old jars, moves the new one in and
     * then starts the game again when a command line is known.
     */
    public static String unixScript(long pid, List<String> oldJars, String newJar, String destJar, String workDir,
                                    List<String> relaunch) {
        StringBuilder sb = new StringBuilder("#!/bin/sh\n");
        sb.append("while kill -0 ").append(pid).append(" 2>/dev/null; do sleep 1; done\n");
        for (String old : oldJars) {
            sb.append("rm -f ").append(shQuote(old)).append('\n');
        }
        sb.append("mv -f ").append(shQuote(newJar)).append(' ').append(shQuote(destJar)).append('\n');
        sb.append("cd ").append(shQuote(workDir)).append('\n');
        if (!relaunch.isEmpty()) {
            sb.append("nohup");
            for (String part : relaunch) {
                sb.append(' ').append(shQuote(part));
            }
            sb.append(" >/dev/null 2>&1 &\n");
        }
        sb.append("rm -f \"$0\"\n");
        return sb.toString();
    }

    public static String windowsScript(long pid, List<String> oldJars, String newJar, String destJar, String workDir,
                                       List<String> relaunch) {
        StringBuilder sb = new StringBuilder("@echo off\r\n");
        sb.append(":wait\r\n");
        sb.append("tasklist /FI \"PID eq ").append(pid).append("\" 2>nul | find \" ").append(pid).append(" \" >nul\r\n");
        sb.append("if errorlevel 1 goto go\r\n");
        sb.append("timeout /t 1 /nobreak >nul\r\n");
        sb.append("goto wait\r\n");
        sb.append(":go\r\n");
        for (String old : oldJars) {
            sb.append("del /f /q ").append(batQuote(old)).append("\r\n");
        }
        sb.append("move /y ").append(batQuote(newJar)).append(' ').append(batQuote(destJar)).append("\r\n");
        sb.append("cd /d ").append(batQuote(workDir)).append("\r\n");
        if (!relaunch.isEmpty()) {
            sb.append("start \"\"");
            for (String part : relaunch) {
                sb.append(' ').append(batQuote(part));
            }
            sb.append("\r\n");
        }
        sb.append("del \"%~f0\"\r\n");
        return sb.toString();
    }
}
