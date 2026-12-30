package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.module.Category;
import dev.xlays.vexel.module.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;

/**
 * After the server drops you (the "Disconnected" screen), counts down and joins the same server
 * again. Leaving the screen yourself (Back to server list) cancels it, and it gives up after the
 * attempt limit.
 */
public final class AutoReconnectModule extends ClientModule {
    private final NumberSetting delaySeconds = add(new NumberSetting("Delay Seconds", 5, 1, 60));
    private final NumberSetting maxAttempts = add(new NumberSetting("Max Attempts", 5, 1, 50));

    private ServerData lastServer;
    private boolean wasInGame;
    private int attempts;
    private int ticksLeft = -1;

    public AutoReconnectModule() {
        super("AutoReconnect", "Rejoins the server after a disconnect.", Category.MISC);
    }

    /** Text to show on the disconnect screen, or null when nothing is scheduled. */
    public String status() {
        if (ticksLeft < 0 || lastServer == null) {
            return null;
        }
        return "Reconnecting to " + lastServer.ip + " in " + ((ticksLeft + 19) / 20) + "s (attempt "
                + (attempts + 1) + "/" + maxAttempts.getInt() + ")";
    }

    @Override
    public void onTick(Minecraft mc) {
        if (mc.level != null && mc.getCurrentServer() != null) {
            lastServer = mc.getCurrentServer();
            wasInGame = true;
            attempts = 0;
            ticksLeft = -1;
            return;
        }
        if (!(mc.screen instanceof DisconnectedScreen) || lastServer == null || !wasInGame && attempts == 0) {
            if (!(mc.screen instanceof ConnectScreen)) {
                ticksLeft = -1;
                if (mc.level == null && mc.screen != null && !(mc.screen instanceof DisconnectedScreen)) {
                    wasInGame = false;
                }
            }
            return;
        }
        if (attempts >= maxAttempts.getInt()) {
            ticksLeft = -1;
            return;
        }
        if (ticksLeft < 0) {
            ticksLeft = (int) Math.round(delaySeconds.get() * 20.0);
        }
        if (ticksLeft-- > 0) {
            return;
        }
        ticksLeft = -1;
        attempts++;
        ServerAddress address = ServerAddress.parseString(lastServer.ip);
        ConnectScreen.startConnecting(new JoinMultiplayerScreen(new TitleScreen()), mc, address, lastServer, false, null);
    }

    @Override
    protected void onDisable() {
        ticksLeft = -1;
        attempts = 0;
        wasInGame = false;
    }
}
