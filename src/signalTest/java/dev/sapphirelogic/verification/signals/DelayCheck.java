package dev.sapphirelogic.verification.signals;

import dev.sapphirelogic.content.block.SapphireDelayBlocks;
import dev.sapphirelogic.content.machine.DelayBody;
import dev.sapphirelogic.tools.signal.DelayLine;
import dev.sapphirelogic.tools.wire.SapphireSignal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.ArrayList;
import java.util.List;

/** 四个朝向各装二十档，紧挨的两块板使用不同节奏，另设一条串联粉线 */
final class DelayCheck {
    private static final int WIDTH = 5;
    private static final int FIRST = 8;
    private static final int END = 76;
    private static final int LAST = FIRST + END + WIDTH + DelayLine.MAX;
    private static final int EARLY = 5;
    private static final int LATE = 9;
    private final List<Circuit> rows = new ArrayList<>();
    private final Circuit series;
    private int age;

    /** 在区块交界处逐层搭建，每一层只测试相同朝向的五个档位 */
    DelayCheck(ServerLevel level) {
        int height = 104;
        for (Direction front : Direction.Plane.HORIZONTAL) {
            for (int first = DelayLine.MIN; first <= DelayLine.MAX; first = first + WIDTH) {
                rows.add(new Circuit(level, new BlockPos(31, height, 31), front));
                height = height + 3;
            }
        }
        series = new Circuit(level, new BlockPos(-32, 108, -32), Direction.NORTH);
    }

    /** 每刻读取一次真实输出，检查完才释放本组位置 */
    boolean finished() {
        if (age > LAST) {
            return true;
        }
        if (age == 0) {
            install();
        }
        if (age >= FIRST) {
            sample(age - FIRST);
        }
        if (age == LAST) {
            for (Circuit row : rows) {
                row.clear();
            }
            series.clear();
            System.out.println("LAB DELAY OK directions=4 settings=1..20 parallel=5 series=5+9");
        }
        age = age + 1;
        return false;
    }

    /** 前后两段只靠蓝晶粉相连，用于检查中途会不会多等一刻 */
    private void install() {
        int delay = DelayLine.MIN;
        for (Circuit row : rows) {
            for (int lane = 0; lane < WIDTH; lane = lane + 1) {
                row.control("sapphire_lever", -1, lane);
                place(row, 0, lane, delay);
                delay = DelayLine.adjust(delay, false);
            }
        }
        series.control("sapphire_lever", -2, 0);
        series.wire(-1, 0);
        place(series, 0, 0, EARLY);
        series.wire(1, 0);
        place(series, 2, 0, LATE);
        series.wire(3, 0);
        // 侧面一直有电，背面断开时不能从这里取电
        series.control("sapphire_lever", 0, 1);
        series.drive(0, 1, true);
    }

    /** 使用实际注册的方块和档位，并检查横向端口 */
    private void place(Circuit row, int forward, int lane, int delay) {
        BlockPos pos = row.at(forward, lane);
        row.support(pos);
        BlockState state = GameBridge.block(SapphireDelayBlocks.ID).defaultBlockState();
        state = state.setValue(BlockStateProperties.HORIZONTAL_FACING, row.front);
        state = state.setValue(DelayBody.DELAY, delay);
        row.put(pos, state);
        DelayBody plate = (DelayBody) state.getBlock();
        if (plate.connects(state, row.front.getClockWise()) || plate.connects(state, row.front.getCounterClockWise())) {
            throw new IllegalStateException("延时器侧面接入了蓝晶线 " + pos);
        }
    }

    /** 信号源的时间表独立于延时器实现，按实际档位回看输入 */
    private void sample(int tick) {
        for (Circuit row : rows) {
            for (int lane = 0; lane < WIDTH; lane = lane + 1) {
                int phase = tick - lane;
                row.drive(-1, lane, pulse(phase));
                BlockPos pos = row.at(0, lane);
                int delay = row.level.getBlockState(pos).getValue(DelayBody.DELAY);
                boolean output = SapphireSignal.read(row.level, row.at(1, lane), row.front.getOpposite());
                if (output != pulse(phase - delay)) {
                    throw new IllegalStateException("延时输出不符 " + pos + " 档位 " + delay + " 第 " + tick + " 刻");
                }
            }
        }
        series.drive(-2, 0, pulse(tick));
        checkWire(1, pulse(tick - EARLY));
        checkWire(3, pulse(tick - EARLY - LATE));
    }

    /** 连续单刻脉冲后保持常亮，经过空白间隔再送一段四刻脉冲 */
    private boolean pulse(int tick) {
        if (tick < 0) {
            return false;
        }
        if (tick < 12) {
            return tick % 2 == 0;
        }
        if (tick < 40) {
            return true;
        }
        return tick >= END - 4 && tick < END;
    }

    /** 验证粉线实际亮灭，而非仅检查延时器自身的指示灯 */
    private void checkWire(int forward, boolean expected) {
        BlockPos pos = series.at(forward, 0);
        BlockState state = series.level.getBlockState(pos);
        if (state.getValue(BlockStateProperties.POWERED) != expected) {
            throw new IllegalStateException("串联后的粉线电平错误 " + pos + " 第 " + age + " 刻");
        }
    }
}
