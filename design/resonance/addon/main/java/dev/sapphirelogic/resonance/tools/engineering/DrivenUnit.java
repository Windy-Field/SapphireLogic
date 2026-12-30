package dev.sapphirelogic.resonance.tools.engineering;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;

/** 传动轴跟随同轴动力源转动 */
public final class DrivenUnit extends MachineEntity {
    /** 初次加载前先当作没有接入动力 */
    public DrivenUnit(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    /** 传动轴可以在没有负载时空转 */
    @Override
    protected void inspect(ServerLevel level) {
        var transmission = Transmission.at(level, worldPosition, getBlockState());
        drive(level, true, transmission.direction());
    }

    /** 区分没有动力源、反向对顶和水轮停转 */
    @Override
    public void operate(ServerLevel level, Player player) {
        var transmission = Transmission.at(level, worldPosition, getBlockState());
        tell(player, transmission.status());
    }
}
