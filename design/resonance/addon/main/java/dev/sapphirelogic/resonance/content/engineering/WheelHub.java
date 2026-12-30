package dev.sapphirelogic.resonance.content.engineering;

import dev.sapphirelogic.resonance.tools.engineering.MachineBlock;
import dev.sapphirelogic.resonance.tools.engineering.MachineEntity;
import dev.sapphirelogic.resonance.tools.engineering.ShaftLoads;
import dev.sapphirelogic.resonance.tools.engineering.Transmission;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;

/** 轮心负责启停、传动和功率分配，实际的水道测量交给对应大小的轮廓 */
public final class WheelHub extends MachineEntity {
    private final WheelChannel channel;
    private final ShaftLoads loads = new ShaftLoads();
    private boolean braking;

    /** 大小水轮共用同一套传动规则 */
    WheelHub(BlockPos pos, BlockState state, WheelChannel channel) {
        super(pos, state);
        this.channel = channel;
    }

    /** 水轮换向才通知同轴设备，顺带更新可能发生变化的接入点 */
    @Override
    protected void inspect(ServerLevel level) {
        var result = channel.measure(level, worldPosition, front());
        int previous = stage();
        braking = commanded(level);
        int direction = result.direction();
        if (braking) {
            direction = 0;
        }
        drive(level, result.clear(), direction);
        if (previous != stage()) {
            Transmission.changed(level, worldPosition, front().getAxis());
        }
        if (direction != 0) {
            loads.locate(level, worldPosition, front().getAxis());
        }
    }

    /** 只有受水流推动的轴才会分配发电功率，电动机没有这一步 */
    @Override
    protected void progress(ServerLevel level) {
        if (stage() >= MachineBlock.FORWARD) {
            loads.share(level, channel.output);
        }
    }

    /** 点轮心可以辨别净空不足、制动和缺少活水 */
    @Override
    public void operate(ServerLevel level, Player player) {
        inspect(level);
        if (stage() == MachineBlock.INCOMPLETE) {
            if (channel == WheelChannel.LARGE) {
                tell(player, "clear_mill_wheel");
            } else {
                tell(player, "clear_wheel");
            }
        } else if (braking) {
            tell(player, "brake");
        } else if (stage() == MachineBlock.IDLE) {
            tell(player, "flow");
        } else {
            super.operate(level, player);
        }
    }
}
