package dev.sapphirelogic.tools.memory;

import dev.sapphirelogic.tools.wire.SapphireSignal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.LinkedHashSet;
import java.util.Set;

/** 用实际区块验证断线、输入缺失、旧快照和宽寄存器，不改变玩家世界的加载范围 */
public final class RegisterCheck {
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final int WIDTH = 64;
    private static final BlockPos LONG_ROW = new BlockPos(-32, 88, -32);
    private static final BlockPos EDGE = new BlockPos(2885, 88, 2895);
    private final ServerLevel level;
    private final BlockState board;
    private final BlockState source;
    private final BlockState air = Blocks.AIR.defaultBlockState();

    /** 方块由各版本已有的注册表适配层提供 */
    public RegisterCheck(ServerLevel level, Block cell, Block power) {
        this.level = level;
        board = cell.defaultBlockState().setValue(MemoryBoard.FRONT, Direction.NORTH);
        source = power.defaultBlockState();
    }

    /** 先查多位同时通知，再查时钟和数据分别处于两个区块的情况 */
    public void verify() {
        checkLongRow();
        checkMissingInput();
        System.out.println("LAB REGISTER OK bits=64 incomplete-row stale-snapshot unloaded-data resume");
    }

    /** 从中间开始一次取走整排通知，即使左端接缝残缺也不能重复扫描右半排 */
    private void checkLongRow() {
        Set<BlockPos> pending = new LinkedHashSet<>();
        for (int index = 0; index < WIDTH; index = index + 1) {
            BlockPos pos = LONG_ROW.east(index);
            BlockState state = board.setValue(MemoryBoard.LEFT, index > 0);
            state = state.setValue(MemoryBoard.RIGHT, index < WIDTH - 1);
            level.setBlock(pos, state.setValue(MemoryBoard.OUTPUT, index % 2 == 0), FLAGS);
            pending.add(pos);
        }
        BlockPos middle = LONG_ROW.east(WIDTH / 2);
        pending.remove(middle);
        RegisterRow row = RegisterRow.find(level, middle, pending);
        require(row != null && pending.isEmpty(), "整排通知没有一次合并");
        String word = row.read(level, middle).displayValue();
        require(word.equals("…1010101010101010…"), "宽寄存器没有显示选中位附近的窗口");

        // 采样之后拆掉一块，整排必须拒绝这份快照，不能只写靠近时钟的一半
        level.setBlock(LONG_ROW.west(), source, FLAGS);
        require(row.sample(level, false), "没有捕获整排时钟上升沿");
        level.setBlock(LONG_ROW, air, FLAGS);
        row.publish(level);
        require(level.getBlockState(middle).getValue(MemoryBoard.OUTPUT), "旧快照改写了拆开的寄存器");
        for (int index = 1; index < WIDTH; index = index + 1) {
            pending.add(LONG_ROW.east(index));
        }
        pending.remove(middle);
        RegisterRow broken = RegisterRow.find(level, middle, pending);
        require(broken == null && pending.isEmpty(), "断缝时仍在逐位重扫");
        for (int index = 1; index < WIDTH; index = index + 1) {
            level.setBlock(LONG_ROW.east(index), air, FLAGS);
        }
        level.setBlock(LONG_ROW.west(), air, FLAGS);
    }

    /** 在未申请常加载票的远端只读入一个区块，刻意让数据触点留在相邻区块 */
    private void checkMissingInput() {
        level.getChunkAt(EDGE);
        level.setBlock(EDGE, board.setValue(MemoryBoard.OUTPUT, true), FLAGS);
        level.setBlock(EDGE.west(), source, FLAGS);
        require(!SapphireSignal.loaded(level, EDGE.south()), "未能建立缺少数据端的测试环境");
        sample();
        require(!SapphireSignal.loaded(level, EDGE.south()), "采样强制加载了数据端");
        checkBit(true, true);

        // 数据区块恢复后仍保持高电平，不能补写错过的上升沿
        level.getChunkAt(EDGE.south());
        sample();
        checkBit(true, true);
        level.setBlock(EDGE.west(), air, FLAGS);
        sample();
        checkBit(true, false);
        level.setBlock(EDGE.west(), source, FLAGS);
        sample();
        checkBit(false, true);
        level.setBlock(EDGE.west(), air, FLAGS);
        level.setBlock(EDGE, air, FLAGS);
    }

    /** 使用与服务器相同的采样和提交顺序，单独推进测试行 */
    private void sample() {
        RegisterRow row = RegisterRow.find(level, EDGE);
        require(row != null, "边界存储单元消失");
        if (row.sample(level, false)) {
            row.publish(level);
        }
    }

    /** 同时核对数据和上次时钟，防止旧高电平在重载后触发一次写入 */
    private void checkBit(boolean value, boolean clock) {
        BlockState state = level.getBlockState(EDGE);
        require(state.getValue(MemoryBoard.OUTPUT) == value, "数据端跨区块时保存值错误");
        require(state.getValue(MemoryBoard.CLOCKED) == clock, "未正确记录上次时钟");
    }

    /** 将本次试验的失败原因交给游戏测试报告 */
    private void require(boolean success, String reason) {
        if (!success) {
            throw new IllegalStateException(reason);
        }
    }
}
