package dev.sapphirelogic.tools.wire;

import dev.sapphirelogic.tools.signal.SignalClock;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** 把不同版本的世界事件和邻居通知接到同一套线路计算逻辑 */
final class WireEvents implements ServerTickEvents.StartWorldTick, ServerTickEvents.EndWorldTick {
    /** 在世界刻开始采样，结束时统一写回并处理粉线通知 */
    static void initialize() {
        WireEvents events = new WireEvents();
        ServerTickEvents.START_WORLD_TICK.register(events);
        ServerTickEvents.END_WORLD_TICK.register(events);
    }

    /** 告诉设备是哪种方块发生了变化，门等设备会忽略来自自身的通知 */
    static void notifyReceiver(ServerLevel level, BlockPos receiver, BlockPos source) {
        Block changed = level.getBlockState(source).getBlock();
        level.neighborChanged(receiver, changed, source);
    }

    /** 旧版没有形状更新队列，台阶两端直接按原版规则计算并写回 */
    static void notifyWire(BlockState state, LevelAccessor level, BlockPos target, Direction back,
                           int flags, int limit) {
        if (!level.getBlockState(target).is(state.getBlock())) {
            return;
        }
        BlockPos neighbor = target.relative(back);
        BlockState neighborState = level.getBlockState(neighbor);
        BlockState existing = level.getBlockState(target);
        BlockState updated = existing.updateShape(back, neighborState, level, target, neighbor);
        Block.updateOrDestroy(existing, updated, level, target, flags, limit);
    }

    /** 在预约方块刻执行之前读取所有已变化的输入 */
    @Override
    public void onStartTick(ServerLevel level) {
        SignalClock.begin(level);
    }

    /** 等世界写入完成再处理剩余变化 */
    @Override
    public void onEndTick(ServerLevel level) {
        SignalClock.finish(level);
        WireNetwork.flush(level);
    }
}
