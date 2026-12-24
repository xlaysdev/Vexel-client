package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.module.Category;
import dev.xlays.vexel.module.BoolSetting;
import dev.xlays.vexel.module.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;

/** Swings your arm every so often so idle-kick timers reset. Head turn is optional (off by default) because it snaps your camera. */
public final class AntiAfkModule extends ClientModule {
    private final NumberSetting seconds = add(new NumberSetting("Interval Seconds", 20, 5, 120));
    private final BoolSetting turnHead = add(new BoolSetting("Turn Head", false));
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
        if (turnHead.get()) {
            player.setYRot(player.getYRot() + (left ? -4.0f : 4.0f));
        }
        player.swing(InteractionHand.MAIN_HAND);
    }

    @Override
    protected void onDisable() {
        ticks = 0;
        left = false;
    }
}
