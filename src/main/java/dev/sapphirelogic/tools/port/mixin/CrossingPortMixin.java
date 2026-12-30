package dev.sapphirelogic.tools.port.mixin;

import dev.sapphirelogic.content.converter.SignalPost;
import dev.sapphirelogic.tools.wire.CrossingBlock;
import dev.sapphirelogic.tools.wire.PostMode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.RedstoneWireBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 红石粉只能连到朝向自己的红色接头，普通红石方块继续使用原版判断 */
@Mixin(RedstoneWireBlock.class)
abstract class CrossingPortMixin {
    /** 原版从粉线朝设备查询，设备的接头朝向与查询方向相反 */
    @Inject(method = "shouldConnectTo(Lnet/minecraft/world/level/block/state/BlockState;"
            + "Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)Z",
            at = @At("HEAD"), cancellable = true)
    private static void sapphirelogicConnectDust(BlockState state, BlockGetter level, BlockPos pos,
                                                  Direction side, CallbackInfoReturnable<Boolean> result) {
        if (state.getBlock() instanceof CrossingBlock) {
            result.setReturnValue(side != null && CrossingBlock.redPort(state, side.getOpposite()));
        } else if (state.getBlock() instanceof SignalPost) {
            result.setReturnValue(side != null && PostMode.redPort(state, side.getOpposite()));
        }
    }
}
