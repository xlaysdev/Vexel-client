package dev.xlays.vexel.mixin;

import dev.xlays.vexel.client.hooks.Hooks;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin {
    /** NoSlow: the movement input is not reduced while you use an item. */
    @Redirect(method = "modifyInput",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isUsingItem()Z"),
            require = 0)
    private boolean vexel$usingItem(LocalPlayer self) {
        return !Hooks.noSlow && self.isUsingItem();
    }

    @Unique
    private boolean vexel$swapped;
    @Unique
    private float vexel$realYaw;
    @Unique
    private float vexel$realPitch;

    /** Silent rotation: the position/rotation packet is built with the spoofed angles, then the real ones come back. */
    @Inject(method = "sendPosition", at = @At("HEAD"), require = 0)
    private void vexel$spoofRotation(CallbackInfo ci) {
        vexel$swapped = false;
        if (Hooks.silentActive) {
            LocalPlayer self = (LocalPlayer) (Object) this;
            vexel$realYaw = self.getYRot();
            vexel$realPitch = self.getXRot();
            self.setYRot(Hooks.silentYaw);
            self.setXRot(Hooks.silentPitch);
            vexel$swapped = true;
        }
    }

    @Inject(method = "sendPosition", at = @At("RETURN"), require = 0)
    private void vexel$restoreRotation(CallbackInfo ci) {
        if (vexel$swapped) {
            LocalPlayer self = (LocalPlayer) (Object) this;
            self.setYRot(vexel$realYaw);
            self.setXRot(vexel$realPitch);
            vexel$swapped = false;
        }
    }
}
