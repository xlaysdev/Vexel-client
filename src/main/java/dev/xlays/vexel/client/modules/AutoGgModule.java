package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.module.Category;
import dev.xlays.vexel.module.NumberSetting;
import dev.xlays.vexel.module.TextSetting;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;

/** Says a short message in chat when the game-over text you list shows up. Nothing else is sent. */
public final class AutoGgModule extends ClientModule {
    private final TextSetting message = add(new TextSetting("Message", "gg"));
    private final TextSetting triggers = add(new TextSetting("Trigger Phrases",
            "you won,winner,victory,game over,has won the game,won the game"));
    private final NumberSetting delaySeconds = add(new NumberSetting("Delay Seconds", 1.0, 0.0, 10.0));
    private final NumberSetting cooldownSeconds = add(new NumberSetting("Cooldown Seconds", 30.0, 5.0, 300.0));
    private int pendingTicks = -1;
    private long lastSentMillis;

    public AutoGgModule() {
        super("AutoGG", "Sends a message when a game-over phrase appears in chat.", Category.MISC);
    }

    @Override
    public void onChat(ClientChatReceivedEvent event) {
        if (pendingTicks >= 0 || message.get().isBlank()) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastSentMillis < (long) (cooldownSeconds.get() * 1000.0)) {
            return;
        }
        String text = event.getMessage().getString().toLowerCase(Locale.ROOT);
        for (String phrase : triggers.get().split(",")) {
            String p = phrase.trim().toLowerCase(Locale.ROOT);
            if (!p.isEmpty() && text.contains(p)) {
                pendingTicks = (int) Math.round(delaySeconds.get() * 20.0);
                return;
            }
        }
    }

    @Override
    public void onTick(Minecraft mc) {
        if (pendingTicks < 0) {
            return;
        }
        if (pendingTicks-- > 0) {
            return;
        }
        pendingTicks = -1;
        if (mc.player != null && mc.player.connection != null) {
            String text = message.get().trim();
            if (!text.isEmpty()) {
                mc.player.connection.sendChat(text);
                lastSentMillis = System.currentTimeMillis();
            }
        }
    }

    @Override
    protected void onDisable() {
        pendingTicks = -1;
    }
}
