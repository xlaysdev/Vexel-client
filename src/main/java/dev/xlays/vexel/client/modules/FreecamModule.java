package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.client.hooks.Hooks;
import dev.xlays.vexel.module.Category;
import dev.xlays.vexel.module.MoveMath;
import dev.xlays.vexel.module.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Detached camera: the movement keys fly the camera (jump up, sneak down) while your character
 * stands still. Needs the camera, input and turn mixins.
 */
public final class FreecamModule extends ClientModule implements Hooks.CameraSource {
    private final NumberSetting speed = add(new NumberSetting("Speed", 0.6, 0.1, 3.0));

    private double x;
    private double y;
    private double z;
    private double prevX;
    private double prevY;
    private double prevZ;
    private float yaw;
    private float pitch;
    private Object level;

    public FreecamModule() {
        super("Freecam", "Fly a detached camera while your character stays put.", Category.RENDER);
    }

    @Override
    protected void onEnable() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) {
            return;
        }
        Vec3 eye = player.getEyePosition();
        x = prevX = eye.x;
        y = prevY = eye.y;
        z = prevZ = eye.z;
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
            return;
        }
        prevX = x;
        prevY = y;
        prevZ = z;
        if (mc.screen != null) {
            return;
        }
        double forward = (mc.options.keyUp.isDown() ? 1 : 0) - (mc.options.keyDown.isDown() ? 1 : 0);
        double strafe = (mc.options.keyLeft.isDown() ? 1 : 0) - (mc.options.keyRight.isDown() ? 1 : 0);
        double[] dir = MoveMath.direction(forward, strafe, yaw);
        double s = speed.get();
        x += dir[0] * s;
        z += dir[1] * s;
        y += ((mc.options.keyJump.isDown() ? 1 : 0) - (mc.options.keyShift.isDown() ? 1 : 0)) * s;
    }

    @Override
    public Hooks.CameraState state(float partialTick) {
        double t = partialTick;
        return new Hooks.CameraState(
                new Vec3(prevX + (x - prevX) * t, prevY + (y - prevY) * t, prevZ + (z - prevZ) * t),
                yaw, pitch, true);
    }

    @Override
    public void turn(double yawDelta, double pitchDelta) {
        yaw += (float) (yawDelta * 0.15);
        pitch = Math.max(-90.0f, Math.min(90.0f, pitch + (float) (pitchDelta * 0.15)));
    }

    @Override
    public boolean blocksPlayerInput() {
        return true;
    }
}
