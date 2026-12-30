package dev.sapphirelogic.verification.signals;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.ArrayList;
import java.util.List;

/** 让每个测试区块先完成一次真实的按钮定时，不把尚未开始模拟的区块算成丢脉冲 */
final class TestArea {
    private static final int LOW = -5;
    private static final int HIGH = 4;
    private static final int CLOCK_HEIGHT = 96;
    private static final int BUTTON_TICKS = 20;
    private final ServerLevel level;
    private final List<BlockPos> clocks = new ArrayList<>();
    private final List<BlockPos> tickets = new ArrayList<>();
    private int age;
    private boolean ready;

    /** 申请临时区块票并记住已有的票，退出时只释放本次申请的部分 */
    TestArea(ServerLevel level) {
        this.level = level;
        for (int x = LOW; x <= HIGH; x = x + 1) {
            for (int z = LOW; z <= HIGH; z = z + 1) {
                if (level.setChunkForced(x, z, true)) {
                    tickets.add(new BlockPos(x, 0, z));
                }
                level.getChunk(x, z);
                clocks.add(new BlockPos(x * 16 + 8, CLOCK_HEIGHT, z * 16 + 8));
            }
        }
    }

    /** 先等区块、实体和预约刻系统全部就绪，再同时按下每个区块的蓝晶按钮 */
    boolean isReady() {
        if (ready) {
            return true;
        }
        if (age == 0) {
            if (!canTick()) {
                return false;
            }
            for (BlockPos pos : clocks) {
                level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
                BlockState state = GameBridge.block("sapphire_button").defaultBlockState();
                level.setBlockAndUpdate(pos, state.setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR));
                GameBridge.press(level, pos);
            }
        }
        check();
        for (BlockPos pos : clocks) {
            boolean on = level.getBlockState(pos).getValue(BlockStateProperties.POWERED);
            if (on != (age < BUTTON_TICKS)) {
                throw new IllegalStateException("区块计时异常 " + pos + " 第 " + age + " 刻");
            }
        }
        if (age == BUTTON_TICKS) {
            ready = true;
            System.out.println("LAB READY " + clocks.size() + " chunks at " + level.getGameTime());
        }
        age = age + 1;
        return ready;
    }

    /** 测量开始后，如果任一区块暂停预约刻，整次测试判为无效 */
    void check() {
        if (!canTick()) {
            throw new IllegalStateException("测试区块中途停止模拟");
        }
    }

    /** 恢复启动前的区块票 */
    void release() {
        for (BlockPos chunk : tickets) {
            level.setChunkForced(chunk.getX(), chunk.getZ(), false);
        }
    }

    /** 可以读取方块并不代表预约刻已经开始执行，两个条件都要核对 */
    private boolean canTick() {
        for (BlockPos pos : clocks) {
            long key = GameBridge.chunkKey(pos);
            if (!level.areEntitiesLoaded(key) || !level.getChunkSource().isPositionTicking(key)) {
                return false;
            }
        }
        return true;
    }
}
