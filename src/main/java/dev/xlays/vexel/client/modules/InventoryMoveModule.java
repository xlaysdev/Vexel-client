package dev.xlays.vexel.client.modules;

import com.mojang.blaze3d.platform.InputConstants;
import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.module.Category;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

/** Keeps the movement keys working while an inventory or chest screen is open. */
public final class InventoryMoveModule extends ClientModule {
    public InventoryMoveModule() {
        super("InventoryMove", "Walk while your inventory is open.", Category.MOVEMENT);
    }

    @Override
    public void onTick(Minecraft mc) {
        if (!(mc.screen instanceof AbstractContainerScreen<?>)) {
            return;
        }
        sync(mc, mc.options.keyUp);
        sync(mc, mc.options.keyDown);
        sync(mc, mc.options.keyLeft);
        sync(mc, mc.options.keyRight);
        sync(mc, mc.options.keyJump);
        sync(mc, mc.options.keySprint);
    }

    private static void sync(Minecraft mc, KeyMapping mapping) {
        InputConstants.Key key = mapping.getKey();
        if (key.getType() == InputConstants.Type.KEYSYM) {
            mapping.setDown(InputConstants.isKeyDown(mc.getWindow(), key.getValue()));
        }
    }
}
