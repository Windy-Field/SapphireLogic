package dev.sapphirelogic.tools.port.mixin;

import dev.sapphirelogic.tools.signal.TorchInputs;
import dev.sapphirelogic.tools.signal.SignalClock;
import dev.sapphirelogic.tools.signal.TimedDevice;
import dev.sapphirelogic.tools.wire.PostLine;
import dev.sapphirelogic.tools.wire.WireNetwork;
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
    /** 设备被替换时清除原来的预约，电平变化仍要通知支撑面上的火把 */
    @Inject(method = "sendBlockUpdated", at = @At("HEAD"))
    private void sapphirelogicMarkPorts(BlockPos pos, BlockState before, BlockState after,
                                        int flags, CallbackInfo callback) {
        ServerLevel level = (ServerLevel) (Object) this;
        if (before.getBlock() != after.getBlock()) {
            WireNetwork.placed(level, pos, after);
            if (before.getBlock() instanceof TimedDevice) {
                SignalClock.forget(level, pos);
            }
        }
        if (before != after) {
            TorchInputs.changed(level, pos, before, after);
            PostLine.changed(level, pos, before, after);
        }
    }
}
