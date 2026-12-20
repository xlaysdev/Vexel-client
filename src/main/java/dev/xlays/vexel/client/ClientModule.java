package dev.xlays.vexel.client;

import dev.xlays.vexel.module.Category;
import dev.xlays.vexel.module.Module;
import net.minecraft.client.Minecraft;

/** A module that can act on the running game. {@link #onTick} is only called while it is enabled. */
public abstract class ClientModule extends Module {
    protected ClientModule(String name, String description, Category category) {
        super(name, description, category, false);
    }

    /** Called every client tick while in a world with a local player. */
    public void onTick(Minecraft mc) {
    }
}
