package dev.xlays.vexel.mixin;

import dev.xlays.vexel.client.hooks.Hooks;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardInput.class)
public abstract class KeyboardInputMixin extends ClientInput {
    /** While Freecam is on, the movement keys move the camera, not the player. */
    @Inject(method = "tick", at = @At("RETURN"), require = 0)
    private void vexel$tick(CallbackInfo ci) {
        if (Hooks.blocksPlayerInput()) {
            this.keyPresses = Input.EMPTY;
            this.moveVector = Vec2.ZERO;
        }
    }
}
