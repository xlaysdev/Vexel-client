package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.module.Category;
import dev.xlays.vexel.module.ModeSetting;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;

/** Puts the time in front of every chat message. */
public final class ChatTimestampModule extends ClientModule {
    private static final DateTimeFormatter H24 = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter H24S = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final DateTimeFormatter H12 = DateTimeFormatter.ofPattern("hh:mm a");

    private final ModeSetting format = add(new ModeSetting("Format", "24h", "24h", "24h + seconds", "12h"));

    public ChatTimestampModule() {
        super("ChatTimestamp", "Adds the time to chat messages.", Category.MISC);
    }

    @Override
    public void onChat(ClientChatReceivedEvent event) {
        DateTimeFormatter formatter = switch (format.get()) {
            case "24h + seconds" -> H24S;
            case "12h" -> H12;
            default -> H24;
        };
        Component stamp = Component.literal("[" + LocalTime.now().format(formatter) + "] ")
                .withStyle(ChatFormatting.GRAY);
        event.setMessage(stamp.copy().append(event.getMessage()));
    }
}
