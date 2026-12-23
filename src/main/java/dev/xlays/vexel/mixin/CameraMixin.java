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
        if (position != null) {
            setPosition(position.x, position.y, position.z);
        }
        setRotation(state.yaw(), state.pitch());
        if (state.detached()) {
            this.detached = true;
        }
    }
}
