package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.module.Category;
import dev.xlays.vexel.module.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

public final class FlyModule extends ClientModule {
    private static final float VANILLA_FLY_SPEED = 0.05f;

    private final NumberSetting speed = add(new NumberSetting("Speed", 1.0, 0.1, 10.0));

    public FlyModule() {
        super("Fly", "Creative-style flight (client side; servers may correct it).", Category.MOVEMENT);
        setKeyCode(71); // G
    }

    @Override
    public void onTick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null) {
            return;
        }
        player.getAbilities().mayfly = true;
        player.getAbilities().flying = true;
        player.getAbilities().setFlyingSpeed((float) (VANILLA_FLY_SPEED * speed.get()));
    }

    @Override
    protected void onDisable() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        player.getAbilities().setFlyingSpeed(VANILLA_FLY_SPEED);
        if (!player.isCreative() && !player.isSpectator()) {
            player.getAbilities().mayfly = false;
            player.getAbilities().flying = false;
        }
    }
}
