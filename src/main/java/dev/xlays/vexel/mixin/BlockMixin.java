package dev.xlays.vexel.mixin;

import dev.xlays.vexel.client.hooks.Hooks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** X-Ray: decides per block whether its faces are drawn at all. Both overloads that the renderer can call are covered. */
@Mixin(Block.class)
public abstract class BlockMixin {
    @Inject(method = "shouldRenderFace(Lnet/minecraft/world/level/block/state/BlockState;"
            + "Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/Direction;)Z",
            at = @At("HEAD"), cancellable = true, require = 0)
    private static void vexel$face(BlockState state, BlockState neighbor, Direction direction,
                                   CallbackInfoReturnable<Boolean> cir) {
        Boolean visible = Hooks.xrayVisible(state);
        if (visible != null) {
            cir.setReturnValue(visible);
        }
    }

    @Inject(method = "shouldRenderFace(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;"
            + "Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/state/BlockState;"
            + "Lnet/minecraft/core/Direction;)Z",
            at = @At("HEAD"), cancellable = true, require = 0)
    private static void vexel$faceAt(BlockGetter level, BlockPos pos, BlockState state, BlockState neighbor,
                                     Direction direction, CallbackInfoReturnable<Boolean> cir) {
        Boolean visible = Hooks.xrayVisible(state);
        if (visible != null) {
            cir.setReturnValue(visible);
        }
    }
}
