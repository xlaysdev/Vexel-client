package dev.xlays.vexel.mixin;

import dev.xlays.vexel.client.hooks.Hooks;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityMixin {
    /** Free Look and Freecam take over mouse movement instead of turning the player. */
    @Inject(method = "turn", at = @At("HEAD"), cancellable = true, require = 0)
    private void vexel$turn(double yawDelta, double pitchDelta, CallbackInfo ci) {
        if (Hooks.onTurn((Entity) (Object) this, yawDelta, pitchDelta)) {
            ci.cancel();
        }
    }

    /** Outline color for Glow. */
    @Inject(method = "getTeamColor", at = @At("RETURN"), cancellable = true, require = 0)
    private void vexel$teamColor(CallbackInfoReturnable<Integer> cir) {
        Integer color = Hooks.glowColor((Entity) (Object) this);
        if (color != null) {
            cir.setReturnValue(color);
        }
    }
}
