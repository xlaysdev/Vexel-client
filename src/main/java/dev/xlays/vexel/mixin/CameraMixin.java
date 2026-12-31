package dev.xlays.vexel.mixin;

import dev.xlays.vexel.client.hooks.Hooks;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow
    protected abstract void setPosition(double x, double y, double z);

    @Shadow
    protected abstract void setRotation(float yRot, float xRot);

    @Shadow
    private boolean detached;

    /** Applies the Freecam / Free Look camera after vanilla has placed the camera. */
    @Inject(method = "setup", at = @At("RETURN"), require = 0)
    private void vexel$setup(Level level, Entity entity, boolean thirdPerson, boolean mirrored,
                             float partialTick, CallbackInfo ci) {
        Hooks.CameraSource source = Hooks.camera;
        if (source == null) {
            return;
        }
        Hooks.CameraState state = source.state(partialTick);
        if (state == null) {
            return;
        }
        Vec3 position = state.position();
        float yaw = state.yaw();
        float pitch = state.pitch();
        if (position != null) {
            setPosition(position.x, position.y, position.z);
        } else if (thirdPerson) {
            // F5 view: vanilla put the camera behind the character's real look direction; put it behind the free view instead.
            Vec3 eye = entity.getEyePosition(partialTick);
            Vec3 look = Vec3.directionFromRotation(pitch, yaw);
            double distance = mirrored ? 4.0 : -4.0;
            setPosition(eye.x + look.x * distance, eye.y + look.y * distance, eye.z + look.z * distance);
            if (mirrored) {
                yaw += 180.0f;
                pitch = -pitch;
            }
        }
        setRotation(yaw, pitch);
        if (state.detached()) {
            this.detached = true;
        }
    }
}
