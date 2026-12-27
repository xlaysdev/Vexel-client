package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.client.hooks.Hooks;
import dev.xlays.vexel.module.Category;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

/** Look around with the mouse while your character keeps facing and walking the original way. */
public final class FreeLookModule extends ClientModule implements Hooks.CameraSource {
    private float yaw;
    private float pitch;
    private Object level;

    public FreeLookModule() {
        super("FreeLook", "Look around without turning your character.", Category.RENDER);
    }

    @Override
    protected void onEnable() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) {
            return;
        }
        yaw = player.getYRot();
        pitch = player.getXRot();
        level = mc.level;
        Hooks.camera = this;
    }

    @Override
    protected void onDisable() {
        if (Hooks.camera == this) {
            Hooks.camera = null;
        }
    }

    @Override
    public void onTick(Minecraft mc) {
        if (mc.level != level) {
            setEnabled(false);
        }
    }

    @Override
    public Hooks.CameraState state(float partialTick) {
        return new Hooks.CameraState(null, yaw, pitch, false);
    }

    @Override
    public void turn(double yawDelta, double pitchDelta) {
        yaw += (float) (yawDelta * 0.15);
        pitch = Math.max(-90.0f, Math.min(90.0f, pitch + (float) (pitchDelta * 0.15)));
    }

    @Override
    public boolean blocksPlayerInput() {
        return false;
    }
}
