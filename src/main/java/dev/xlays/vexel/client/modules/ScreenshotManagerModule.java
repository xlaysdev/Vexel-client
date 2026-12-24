package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.module.Category;
import dev.xlays.vexel.module.ModeSetting;
import java.io.File;
import java.time.LocalDate;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.neoforged.neoforge.client.event.ScreenshotEvent;

/** Files screenshots into sub-folders (by date or by server) instead of one big folder. */
public final class ScreenshotManagerModule extends ClientModule {
    private final ModeSetting sort = add(new ModeSetting("Sort By", "Date", "Date", "Server", "Date + Server"));

    public ScreenshotManagerModule() {
        super("ScreenshotManager", "Sorts screenshots into folders.", Category.MISC);
    }

    @Override
    public void onScreenshot(ScreenshotEvent event) {
        File original = event.getScreenshotFile();
        File parent = original == null ? null : original.getParentFile();
        if (parent == null) {
            return;
        }
        String folder = switch (sort.get()) {
            case "Server" -> serverName();
            case "Date + Server" -> LocalDate.now() + File.separator + serverName();
            default -> LocalDate.now().toString();
        };
        File dir = new File(parent, folder);
        if (dir.isDirectory() || dir.mkdirs()) {
            event.setScreenshotFile(new File(dir, original.getName()));
        }
    }

    private static String serverName() {
        ServerData server = Minecraft.getInstance().getCurrentServer();
        String raw = server == null ? "singleplayer" : server.ip;
        String clean = raw.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9._-]+", "_");
        return clean.isEmpty() ? "unknown" : clean;
    }
}
