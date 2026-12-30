package dev.sapphirelogic.tools.port.mixin;

import dev.sapphirelogic.tools.wire.CrossingBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 拆交叉线时保留当前画面，等服务端确认取下的是粉线还是盖板 */
@Mixin(MultiPlayerGameMode.class)
abstract class CrossingBreakMixin {
    /** 客户端照常发送左键请求，只跳过把交叉点整格替换成空气的预测 */
    @Inject(method = "destroyBlock", at = @At("HEAD"), cancellable = true)
    private void sapphirelogicKeepLowerLayer(BlockPos pos, CallbackInfoReturnable<Boolean> result) {
        var level = Minecraft.getInstance().level;
        if (level != null && level.getBlockState(pos).getBlock() instanceof CrossingBlock) {
            result.setReturnValue(false);
        }
    }
}
