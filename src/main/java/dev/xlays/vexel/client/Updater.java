package dev.xlays.vexel.client;

import dev.xlays.vexel.module.UpdateCheck;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.neoforged.fml.loading.FMLPaths;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Looks at the rolling "latest" GitHub release for a newer CI build, downloads it on request and swaps the jar
 * once the game has exited. Everything network related runs on a daemon thread, never on the render thread.
 */
public final class Updater {
    public enum State { IDLE, CHECKING, UP_TO_DATE, AVAILABLE, DOWNLOADING, READY, FAILED }

    private static final Logger LOGGER = LoggerFactory.getLogger("Vexel/Updater");
    private static final String API = "https://api.github.com/repos/xlaysdev/Vexel-client/releases/tags/latest";
    private static final long MAX_BYTES = 64L * 1024 * 1024;

    private static volatile State state = State.IDLE;
    private static volatile String current = "";
    private static volatile String message = "";
    private static volatile UpdateCheck.Remote remote;
    private static volatile Path staged;
    private static volatile int stamp;
    private static volatile boolean chatNotice;

    private Updater() {
    }

    public static State state() {
        return state;
    }

    public static String current() {
        return current;
    }

    public static String message() {
        return message;
    }

    public static UpdateCheck.Remote remote() {
        return remote;
    }

    /** Changes whenever anything a screen might show has changed. */
    public static int stamp() {
        return stamp;
    }

    /** True once after a newer build was found, so the chat line is shown a single time. */
    public static boolean takeChatNotice() {
        if (chatNotice) {
            chatNotice = false;
            return true;
        }
        return false;
    }

    private static void set(State next, String text) {
        state = next;
        message = text;
        stamp++;
    }

    public static void check(String currentVersion) {
        current = currentVersion;
        if (state == State.CHECKING || state == State.DOWNLOADING) {
            return;
        }
        set(State.CHECKING, "Checking for updates...");
        Thread thread = new Thread(Updater::runCheck, "Vexel-UpdateCheck");
        thread.setDaemon(true);
        thread.start();
    }

    private static HttpClient http() {
        return HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL)
                .connectTimeout(Duration.ofSeconds(10)).build();
    }

    private static void runCheck() {
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(API)).timeout(Duration.ofSeconds(15))
                    .header("Accept", "application/vnd.github+json").header("User-Agent", "Vexel-client").build();
            HttpResponse<String> response = http().send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 404) {
                set(State.UP_TO_DATE, "No published build yet");
                return;
            }
            if (response.statusCode() != 200) {
                set(State.FAILED, "Update check failed: HTTP " + response.statusCode());
                return;
            }
            Optional<UpdateCheck.Remote> found = UpdateCheck.parseRelease(response.body());
            if (found.isPresent() && UpdateCheck.isNewer(current, found.get())) {
                remote = found.get();
                chatNotice = true;
                set(State.AVAILABLE, "Update available: build " + found.get().build());
            } else {
                set(State.UP_TO_DATE, "Vexel is up to date");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            set(State.FAILED, "Update check interrupted");
        } catch (IOException | RuntimeException e) {
            LOGGER.warn("Update check failed", e);
            set(State.FAILED, "Update check failed: " + e.getClass().getSimpleName());
        }
    }

    public static void download() {
        UpdateCheck.Remote target = remote;
        if (target == null || state != State.AVAILABLE && state != State.FAILED) {
            return;
        }
        set(State.DOWNLOADING, "Downloading build " + target.build() + "...");
        Thread thread = new Thread(() -> runDownload(target), "Vexel-UpdateDownload");
        thread.setDaemon(true);
        thread.start();
    }

    private static void runDownload(UpdateCheck.Remote target) {
        try {
            Path dir = FMLPaths.MODSDIR.get().resolve(".vexel-update");
            Files.createDirectories(dir);
            Path file = dir.resolve(target.jarName());
            HttpRequest request = HttpRequest.newBuilder(URI.create(target.url())).timeout(Duration.ofSeconds(120))
                    .header("User-Agent", "Vexel-client").build();
            HttpResponse<InputStream> response = http().send(request, HttpResponse.BodyHandlers.ofInputStream());
            if (response.statusCode() != 200) {
                set(State.FAILED, "Download failed: HTTP " + response.statusCode());
                return;
            }
            Path part = dir.resolve(target.jarName() + ".part");
            try (InputStream in = response.body()) {
                long copied = copyLimited(in, part);
                if (target.size() > 0 && copied != target.size()) {
                    Files.deleteIfExists(part);
                    set(State.FAILED, "Download incomplete (" + copied + " of " + target.size() + " bytes)");
                    return;
                }
            }
            byte[] head = new byte[4];
            try (InputStream in = Files.newInputStream(part)) {
                if (in.read(head) < 4 || !UpdateCheck.looksLikeJar(head)) {
                    Files.deleteIfExists(part);
                    set(State.FAILED, "Downloaded file is not a jar");
                    return;
                }
            }
            Files.move(part, file, StandardCopyOption.REPLACE_EXISTING);
            staged = file;
            set(State.READY, "Build " + target.build() + " downloaded. Restart to install.");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            set(State.FAILED, "Download interrupted");
        } catch (IOException | RuntimeException e) {
            LOGGER.warn("Update download failed", e);
            set(State.FAILED, "Download failed: " + e.getClass().getSimpleName());
        }
    }

    private static long copyLimited(InputStream in, Path target) throws IOException {
        long total = 0;
        byte[] buffer = new byte[64 * 1024];
        try (var out = Files.newOutputStream(target)) {
            int n;
            while ((n = in.read(buffer)) > 0) {
                total += n;
                if (total > MAX_BYTES) {
                    throw new IOException("file too large");
                }
                out.write(buffer, 0, n);
            }
        }
        return total;
    }

    /**
     * Starts a detached script that installs the downloaded jar after this process has exited, then closes the
     * game. The script also tries to start the game again with the same command line when the OS exposes it.
     */
    public static void installAndQuit(Minecraft mc) {
        Path newJar = staged;
        UpdateCheck.Remote target = remote;
        if (state != State.READY || newJar == null || target == null || !Files.isRegularFile(newJar)) {
            return;
        }
        try {
            Path mods = FMLPaths.MODSDIR.get();
            List<String> old = new ArrayList<>();
            try (Stream<Path> list = Files.list(mods)) {
                list.filter(Files::isRegularFile).forEach(p -> {
                    String name = p.getFileName().toString().toLowerCase(Locale.ROOT);
                    if (name.startsWith("vexel") && name.endsWith(".jar")) {
                        old.add(p.toAbsolutePath().toString());
                    }
                });
            }
            String dest = mods.resolve(target.jarName()).toAbsolutePath().toString();
            String work = FMLPaths.GAMEDIR.get().toAbsolutePath().toString();
            List<String> relaunch = new ArrayList<>();
            ProcessHandle.Info info = ProcessHandle.current().info();
            if (info.command().isPresent() && info.arguments().isPresent() && info.arguments().get().length > 0) {
                relaunch.add(info.command().get());
                relaunch.addAll(List.of(info.arguments().get()));
            }
            long pid = ProcessHandle.current().pid();
            boolean windows = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
            Path script = mods.resolve(".vexel-update").resolve(windows ? "install.bat" : "install.sh");
            String body = windows
                    ? UpdateCheck.windowsScript(pid, old, newJar.toAbsolutePath().toString(), dest, work, relaunch)
                    : UpdateCheck.unixScript(pid, old, newJar.toAbsolutePath().toString(), dest, work, relaunch);
            Files.writeString(script, body);
            ProcessBuilder builder = windows
                    ? new ProcessBuilder("cmd", "/c", "start", "\"\"", "/min", script.toAbsolutePath().toString())
                    : new ProcessBuilder("sh", "-c", "nohup sh " + UpdateCheck.shQuote(script.toAbsolutePath().toString())
                            + " >/dev/null 2>&1 &");
            builder.directory(mods.toFile());
            builder.start();
            set(State.READY, "Closing the game to install...");
            mc.stop();
        } catch (IOException | RuntimeException e) {
            LOGGER.warn("Could not start the installer", e);
            set(State.FAILED, "Could not start the installer: " + e.getClass().getSimpleName());
        }
    }
}
