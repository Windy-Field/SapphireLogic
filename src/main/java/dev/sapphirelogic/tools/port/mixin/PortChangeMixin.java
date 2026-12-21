package dev.sapphirelogic.tools.port.mixin;

import dev.sapphirelogic.tools.port.CableBook;
import dev.sapphirelogic.tools.port.SocketDevice;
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
    /** 只把有端口的方块加入待处理队列，保留原版更新流程 */
    @Inject(method = "sendBlockUpdated", at = @At("HEAD"))
    private void sapphirelogicMarkPorts(BlockPos pos, BlockState before, BlockState after,
                                        int flags, CallbackInfo callback) {
        if (before.getBlock() instanceof SocketDevice) {
            ServerLevel level = (ServerLevel) (Object) this;
            CableBook.get(level).mark(pos, before.getBlock() != after.getBlock());
        }
    }
}
