package dev.sapphirelogic.tools.wire;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;

/** 把不同版本的世界事件和邻居通知接到同一套线路计算逻辑 */
final class WireEvents implements ServerTickEvents.EndWorldTick {
    /** 注册一次世界刻结束事件，处理读档和形状更新期间暂存的坐标 */
    static void initialize() {
        ServerTickEvents.END_WORLD_TICK.register(new WireEvents());
    }

    /** 告诉设备是哪种方块发生了变化，门等设备会忽略来自自身的通知 */
    static void notifyReceiver(ServerLevel level, BlockPos receiver, BlockPos source) {
        Block changed = level.getBlockState(source).getBlock();
        level.neighborChanged(receiver, changed, source);
    }

    /** 等世界写入完成再处理剩余变化 */
    @Override
    public void onEndTick(ServerLevel level) {
        WireNetwork.flush(level);
    }
}
