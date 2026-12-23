package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.module.Category;
import dev.xlays.vexel.module.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;

/** Swings your arm and turns your head a little every so often so idle-kick timers reset. */
public final class AntiAfkModule extends ClientModule {
    private final NumberSetting seconds = add(new NumberSetting("Interval Seconds", 20, 5, 120));
    private int ticks;
    private boolean left;

    public AntiAfkModule() {
        super("AntiAFK", "Stops idle kicks.", Category.MISC);
    }

    @Override
    public void onTick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null) {
            return;
        }
        if (++ticks < seconds.getInt() * 20) {
            return;
        }
        ticks = 0;
        left = !left;
        player.setYRot(player.getYRot() + (left ? -4.0f : 4.0f));
        player.swing(InteractionHand.MAIN_HAND);
    }
}
