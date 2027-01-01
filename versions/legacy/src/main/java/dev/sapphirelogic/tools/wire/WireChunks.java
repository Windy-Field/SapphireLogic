package dev.sapphirelogic.tools.wire;

import dev.sapphirelogic.tools.memory.MemoryBoard;
import dev.sapphirelogic.tools.signal.SignalClock;
import dev.sapphirelogic.tools.signal.TimedDevice;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

import java.util.function.Predicate;

/** 读档和区块边界变化时补一次更新，平时不扫描地图 */
final class WireChunks implements ServerChunkEvents.Load, ServerChunkEvents.Unload, Predicate<BlockState> {
    private static final int SIZE = SectionPos.SECTION_SIZE;

    /** 注册加载和卸载事件 */
    static void initialize() {
        WireChunks listener = new WireChunks();
        ServerChunkEvents.CHUNK_LOAD.register(listener);
        ServerChunkEvents.CHUNK_UNLOAD.register(listener);
    }

    /** 旧存档中已经放好的蓝宝石块和线路也能重新接通 */
    @Override
    public void onChunkLoad(ServerLevel level, LevelChunk chunk) {
        refresh(level, chunk, false);
    }

    /** 卸载时只需要通知边界另一侧仍然存在的线路 */
    @Override
    public void onChunkUnload(ServerLevel level, LevelChunk chunk) {
        refresh(level, chunk, true);
    }

    /** 利用区段调色板快速跳过没有蓝晶元件的区段 */
    @Override
    public boolean test(BlockState state) {
        Block block = state.getBlock();
        return block instanceof SapphireWireBlock || block instanceof WirePort;
    }

    /** 只从事件携带的区块读数据，等世界刻结束时再处理更新 */
    private void refresh(ServerLevel level, LevelChunk chunk, boolean borderOnly) {
        LevelChunkSection[] sections = chunk.getSections();
        for (int index = 0; index < sections.length; index = index + 1) {
            LevelChunkSection section = sections[index];
            if (!section.maybeHas(this)) {
                continue;
            }
            int sectionY = level.getSectionYFromSectionIndex(index);
            int bottom = SectionPos.sectionToBlockCoord(sectionY);
            scanSection(level, chunk, section, bottom, borderOnly);
        }
    }

    /** 区块内部标记当前位置，边缘同时标记相邻区块中的接点 */
    private void scanSection(ServerLevel level, LevelChunk chunk, LevelChunkSection section,
                             int bottom, boolean borderOnly) {
        int left = chunk.getPos().getMinBlockX();
        int front = chunk.getPos().getMinBlockZ();
        for (int x = 0; x < SIZE; x = x + 1) {
            for (int z = 0; z < SIZE; z = z + 1) {
                boolean edge = x == 0 || z == 0 || x == SIZE - 1 || z == SIZE - 1;
                for (int y = 0; y < SIZE; y = y + 1) {
                    BlockState state = section.getBlockState(x, y, z);
                    if (!borderOnly && state.getBlock() instanceof MemoryBoard) {
                        var cell = new BlockPos(left + x, bottom + y, front + z);
                        SignalClock.registers(level).loaded(cell);
                    }
                    if (borderOnly && state.getBlock() instanceof TimedDevice) {
                        SignalClock.forget(level, new BlockPos(left + x, bottom + y, front + z));
                    }
                    if (borderOnly && !edge) {
                        continue;
                    }
                    if (test(state)) {
                        BlockPos pos = new BlockPos(left + x, bottom + y, front + z);
                        if (!borderOnly && state.getBlock() instanceof SapphireWireBlock) {
                            WireRecovery.remember(level, pos);
                        }
                        if (edge) {
                            if (!borderOnly) {
                                SignalClock.registers(level).borderLoaded(pos);
                            }
                            WireNetwork.markAround(level, pos);
                        } else {
                            WireNetwork.mark(level, pos);
                        }
                    }
                }
            }
        }
    }
}
