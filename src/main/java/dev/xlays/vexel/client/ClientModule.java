package dev.xlays.vexel.client;

import dev.xlays.vexel.module.Category;
import dev.xlays.vexel.module.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** A module that can act on the running game. Hooks are only called while it is enabled. */
public abstract class ClientModule extends Module {
    protected ClientModule(String name, String description, Category category,
                           boolean enabledByDefault, boolean holdToActivate) {
        super(name, description, category, enabledByDefault, holdToActivate);
    }

    protected ClientModule(String name, String description, Category category) {
        this(name, description, category, false, false);
    }

    /** Called every client tick while in a world with a local player. */
    public void onTick(Minecraft mc) {
    }

    /** Called after the in-game HUD has been drawn. */
    public void onRenderHud(GuiGraphics graphics, Minecraft mc) {
    }
}
