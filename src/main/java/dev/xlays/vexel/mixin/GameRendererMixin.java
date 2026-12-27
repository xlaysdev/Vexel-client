package dev.xlays.vexel.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.xlays.vexel.client.hooks.Hooks;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    /** NoHurtCam: removes the camera shake when you take damage. */
    @Inject(method = "bobHurt", at = @At("HEAD"), cancellable = true, require = 0)
    private void vexel$bobHurt(PoseStack poseStack, float partialTick, CallbackInfo ci) {
        if (Hooks.noHurtCam) {
            ci.cancel();
        }
    }
}
