package dev.xlays.vexel.mixin;

import dev.xlays.vexel.client.hooks.Hooks;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    /** Glow: makes the game draw the spectral outline on chosen entities. */
    @Inject(method = "shouldEntityAppearGlowing", at = @At("HEAD"), cancellable = true, require = 0)
    private void vexel$glow(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (Hooks.shouldGlow(entity)) {
            cir.setReturnValue(true);
        }
    }
}
