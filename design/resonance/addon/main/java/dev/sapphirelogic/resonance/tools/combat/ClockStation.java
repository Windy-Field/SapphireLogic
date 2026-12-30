package dev.sapphirelogic.resonance.tools.combat;

import dev.sapphirelogic.tools.memory.MemoryBoard;
import dev.sapphirelogic.tools.signal.SapphireButton;
import dev.sapphirelogic.tools.signal.SapphireLamp;
import dev.sapphirelogic.tools.signal.SapphireLever;
import dev.sapphirelogic.tools.wire.SapphireSignal;
import dev.sapphirelogic.tools.wire.SapphireWireBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** 钟庭的一角。拉杆同时控制复位线和非门，玩家用左边的按钮把非门输出写入存储单元 */
final class ClockStation {
    private static final Identifier INVERTER = Identifier.parse("sapphirelogic:not_gate");
    private static final int OFFSET = 9;
    private final BlockPos cell;
    private final Direction front;
    final BlockPos button;
    final BlockPos lamp;
    private final BlockPos reset;
    private final BlockPos inverter;
    private final BlockPos ready;
    private boolean enabled;
    private boolean empty;

    /** 四套电路都绕中心旋转，按存储单元的正面区分左边的时钟和右边的复位 */
    ClockStation(BlockPos center, Direction front) {
        this.front = front;
        cell = center.relative(front, OFFSET).relative(front.getClockWise(), OFFSET);
        button = at(-3, 0);
        lamp = at(0, 1);
        reset = at(3, 0);
        inverter = at(0, -3);
        ready = at(-1, -2);
    }

    /** 巨像只能拨动复位拉杆，数据、时钟和输出都由玩家可以拆开查看的电路决定 */
    void enable(ServerLevel level, boolean active) {
        enabled = false;
        empty = false;
        if (!intact(level)) {
            return;
        }
        setLever(level, reset, !active);
        enabled = active;
        empty = !level.getBlockState(cell).getValue(MemoryBoard.OUTPUT);
    }

    /** 只接受本轮从零写到一的动作。按住上轮的按钮或预先写入都不会多挡一击 */
    boolean captured(ServerLevel level) {
        if (!enabled || !SapphireSignal.loaded(level, cell)) {
            return false;
        }
        var state = level.getBlockState(cell);
        if (!(state.getBlock() instanceof MemoryBoard)) {
            return false;
        }
        if (!state.getValue(MemoryBoard.OUTPUT)) {
            empty = true;
            return false;
        }
        if (!empty || !stored(level)) {
            return false;
        }
        empty = false;
        return level.getBlockState(button).getValue(BlockStateProperties.POWERED)
                && level.getBlockState(ready).getValue(BlockStateProperties.LIT)
                && SapphireSignal.read(level, cell, front.getCounterClockWise());
    }

    /** 按钮弹起后读 Q 而不再读 CLK，第四拍前复位或拆走机器会失去存下的攻击 */
    boolean stored(ServerLevel level) {
        if (!enabled || !intact(level)) {
            return false;
        }
        return !level.getBlockState(reset).getValue(BlockStateProperties.POWERED)
                && level.getBlockState(cell).getValue(MemoryBoard.OUTPUT)
                && level.getBlockState(lamp).getValue(BlockStateProperties.LIT);
    }

    /** 只给当前能写入的按钮作提示，缺失的机器不会被凭空补回 */
    boolean lit(ServerLevel level) {
        if (!enabled || !SapphireSignal.loaded(level, ready) || !SapphireSignal.loaded(level, button)) {
            return false;
        }
        var state = level.getBlockState(ready);
        return state.getBlock() instanceof SapphireLamp && state.getValue(BlockStateProperties.LIT)
                && level.getBlockState(button).getBlock() instanceof SapphireButton;
    }

    /** 检查存储单元和非门的朝向，防止拆掉灯或用别的发光方块冒充有效读数 */
    private boolean intact(ServerLevel level) {
        if (!loaded(level)) {
            return false;
        }
        var memory = level.getBlockState(cell);
        if (!(memory.getBlock() instanceof MemoryBoard) || memory.getValue(MemoryBoard.FRONT) != front) {
            return false;
        }
        var gate = level.getBlockState(inverter);
        if (!INVERTER.equals(BuiltInRegistries.BLOCK.getKey(gate.getBlock()))) {
            return false;
        }
        if (gate.getValue(BlockStateProperties.HORIZONTAL_FACING) != front) {
            return false;
        }
        if (!(level.getBlockState(lamp).getBlock() instanceof SapphireLamp)
                || !(level.getBlockState(ready).getBlock() instanceof SapphireLamp)
                || !(level.getBlockState(button).getBlock() instanceof SapphireButton)
                || !(level.getBlockState(reset).getBlock() instanceof SapphireLever)) {
            return false;
        }
        return connected(level);
    }

    /** 四个角都在已加载区块内，才读取中间的电路 */
    private boolean loaded(ServerLevel level) {
        return SapphireSignal.loaded(level, at(-3, -4)) && SapphireSignal.loaded(level, at(3, -4))
                && SapphireSignal.loaded(level, at(-3, 1)) && SapphireSignal.loaded(level, at(3, 1));
    }

    /** 两条控制线和绕到非门背后的复位支路都要连好 */
    private boolean connected(ServerLevel level) {
        for (int step = 1; step <= 2; step = step + 1) {
            if (!wire(level, -step, 0) || !wire(level, step, 0) || !wire(level, 0, -step)) {
                return false;
            }
        }
        for (int step = 0; step <= 3; step = step + 1) {
            if (!wire(level, step, -4) || !wire(level, 3, -1 - step)) {
                return false;
            }
        }
        return true;
    }

    /** 揭开绝缘盖板不会改变线路的通断 */
    private boolean wire(ServerLevel level, int right, int forward) {
        return level.getBlockState(at(right, forward)).getBlock() instanceof SapphireWireBlock;
    }

    /** 用局部坐标把建筑图里的接点换到世界坐标 */
    private BlockPos at(int right, int forward) {
        return cell.relative(front, forward).relative(front.getClockWise(), right);
    }

    /** 只在换拍时切换真实拉杆，避免每刻重复发送邻居更新和机械声 */
    static void setLever(ServerLevel level, BlockPos pos, boolean on) {
        if (!SapphireSignal.loaded(level, pos)) {
            return;
        }
        var state = level.getBlockState(pos);
        if (state.getBlock() instanceof SapphireLever && state.getValue(BlockStateProperties.POWERED) != on) {
            level.setBlockAndUpdate(pos, state.setValue(BlockStateProperties.POWERED, on));
        }
    }
}
