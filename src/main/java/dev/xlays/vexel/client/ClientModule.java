package dev.xlays.vexel.client;

import dev.xlays.vexel.client.render.RenderContext;
import dev.xlays.vexel.module.Category;
import dev.xlays.vexel.module.Module;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;
import net.neoforged.neoforge.client.event.ScreenshotEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** A module that can act on the running game. Hooks are only called while the module is enabled. */
public abstract class ClientModule extends Module {
    protected ClientModule(String name, String description, Category category) {
        super(name, description, category, false);
    }

    /** Called every client tick while in a world with a local player. */
    public void onTick(Minecraft mc) {
    }

    /** Called every frame in first person, for drawing overlays in world space. */
    public void onRender(RenderContext context) {
    }

    /** Called when an item tooltip is being built. */
    public void onTooltip(ItemTooltipEvent event) {
    }

    /** Called when a chat message arrives, before it is shown. */
    public void onChat(ClientChatReceivedEvent event) {
    }

    /** Called when a screenshot has been taken, before it is saved. */
    public void onScreenshot(ScreenshotEvent event) {
    }
}
