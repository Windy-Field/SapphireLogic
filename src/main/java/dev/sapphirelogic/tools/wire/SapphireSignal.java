package dev.sapphirelogic.tools.wire;

import dev.sapphirelogic.tools.port.CableBook;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;

/** 逻辑门、指示灯和线路共用的蓝晶信号读取规则 */
public final class SapphireSignal {
    /** 读取相邻一格朝向自己的输出，供指示灯和逻辑门使用 */
    public static boolean read(Level level, BlockPos pos, Direction side) {
        int input = CableBook.input(level, pos, side);
        if (input >= 0) {
            return input != 0;
        }
        BlockPos next = pos.relative(side);
        if (!loaded(level, next)) {
            return false;
        }
        BlockState state = level.getBlockState(next);
        if (state.getBlock() instanceof SapphireWireBlock) {
            return state.getValue(SapphireWireBlock.POWERED);
        }
        return emits(level, next, side.getOpposite());
    }

    /** 只有真正的输出端口才是电源，旧的线段亮灭状态不参与供电判断 */
    static boolean emits(Level level, BlockPos pos, Direction face) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof WirePort)) {
            return false;
        }
        if (level instanceof ServerLevel && CableBook.isolated((ServerLevel) level, pos, face)) {
            return false;
        }
        WirePort port = (WirePort) state.getBlock();
        return port.connects(state, face) && port.outputs(state, face);
    }

    /** 线路到区块边缘时停止搜索，不能因为通电而强制加载远处的地图 */
    public static boolean loaded(LevelReader level, BlockPos pos) {
        if (!(level instanceof ServerLevel)) {
            return true;
        }
        ServerLevel server = (ServerLevel) level;
        int chunkX = SectionPos.blockToSectionCoord(pos.getX());
        int chunkZ = SectionPos.blockToSectionCoord(pos.getZ());
        return server.getChunkSource().getChunkNow(chunkX, chunkZ) != null;
    }
}
