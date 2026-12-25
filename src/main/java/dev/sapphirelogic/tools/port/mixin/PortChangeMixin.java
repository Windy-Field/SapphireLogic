package dev.sapphirelogic.tools.port.mixin;

import dev.sapphirelogic.tools.port.CableBook;
import dev.sapphirelogic.tools.port.SocketDevice;
import dev.sapphirelogic.tools.signal.TorchInputs;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 统一监听服务端已完成的方块变更，开关和逻辑门无需各自扫描连线 */
@Mixin(ServerLevel.class)
abstract class PortChangeMixin {
    /** 端口变动需要更新电平，沿线方块形状改变还要复查能否通行 */
    @Inject(method = "sendBlockUpdated", at = @At("HEAD"))
    private void sapphirelogicMarkPorts(BlockPos pos, BlockState before, BlockState after,
                                        int flags, CallbackInfo callback) {
        ServerLevel level = (ServerLevel) (Object) this;
        CableBook book = CableBook.get(level);
        if (before.getBlock() instanceof SocketDevice) {
            book.mark(level, pos, before.getBlock() != after.getBlock());
        }
        if (before != after) {
            TorchInputs.changed(level, pos, before, after);
            book.terrainChanged(level, pos, before, after);
        }
    }
}
