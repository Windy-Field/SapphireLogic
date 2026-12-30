package dev.sapphirelogic.verification.signals;

import dev.sapphirelogic.tools.wire.CrossingBlock;
import dev.sapphirelogic.tools.wire.SapphireSignal;
import dev.sapphirelogic.tools.wire.SapphireWireBlock;
import dev.sapphirelogic.tools.wire.WireRoute;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.ArrayList;
import java.util.List;

/** 用真实粉线测试两种直线、四种拐角和两类上层材料，覆盖反向送电与全断电 */
final class CrossingCheck {
    private static final int INTERVAL = 5;
    private static final int[] INPUTS = {0, 1, 3, 2, 0, 2, 3, 1, 0};
    private final ServerLevel level;
    private final List<Sample> samples = new ArrayList<>();
    private int age;

    /** 在单独楼层铺线，避免和读带机、触电测试互相供电 */
    CrossingCheck(ServerLevel level) {
        this.level = level;
    }

    /** 每种组合保持五刻，检查信号稳定后两端读到的真实数值 */
    boolean finished() {
        if (age == 0) {
            int column = -32;
            for (WireRoute route : WireRoute.values()) {
                samples.add(new Sample(new BlockPos(column, 119, 0), route, false));
                samples.add(new Sample(new BlockPos(column, 119, 16), route, true));
                column = column + 12;
            }
        }
        if (age >= INPUTS.length * INTERVAL) {
            if (age == INPUTS.length * INTERVAL) {
                for (Sample sample : samples) {
                    sample.board.clear();
                }
                System.out.println("CROSSING CHECK layouts=" + samples.size() + " states=" + INPUTS.length);
                age = age + 1;
            }
            return true;
        }
        int index = age / INTERVAL;
        int mask = INPUTS[index];
        for (Sample sample : samples) {
            if (age % INTERVAL == 0) {
                sample.drive(mask, index > 4);
            }
            if (age % INTERVAL == INTERVAL - 1) {
                sample.verify(mask, index > 4);
            }
        }
        age = age + 1;
        return false;
    }

    /** 每条线路的两个端点都可以放置电源，四个方向各自有两格普通粉线 */
    private final class Sample {
        private final Circuit board;
        private final WireRoute bottom;
        private final boolean red;
        private final List<Direction> lower = new ArrayList<>();
        private final List<Direction> upper = new ArrayList<>();

        /** 把样品放在区块边沿，顺便验证邻区块的接头 */
        Sample(BlockPos center, WireRoute route, boolean red) {
            board = new Circuit(level, center, Direction.NORTH);
            bottom = route;
            this.red = red;
            CrossingBlock.Surface material = CrossingBlock.Surface.SAPPHIRE;
            if (red) {
                material = CrossingBlock.Surface.REDSTONE;
            }
            board.support(center);
            BlockState crossing = CrossingBlock.state(route, material);
            board.put(center, crossing);
            // 上层粉线只增加触点，不能在板面上垫出第二级台阶
            var shape = crossing.getCollisionShape(level, center);
            require(!shape.isEmpty() && shape.max(Direction.Axis.Y) == 0.125, "crossing height");
            checkRotation(crossing);
            for (Direction side : Direction.Plane.HORIZONTAL) {
                if (route.includes(side)) {
                    lower.add(side);
                } else {
                    upper.add(side);
                }
                for (int step = 1; step <= 2; step = step + 1) {
                    BlockPos point = center.relative(side, step);
                    if (red && !route.includes(side)) {
                        board.support(point);
                        board.put(point, Blocks.REDSTONE_WIRE.defaultBlockState());
                    } else {
                        board.wire(point);
                    }
                }
            }
        }

        /** 用旋转和镜像前后的端口核对结构放置效果 */
        private void checkRotation(BlockState state) {
            for (Direction side : Direction.Plane.HORIZONTAL) {
                for (Rotation turn : Rotation.values()) {
                    var route = state.rotate(turn).getValue(CrossingBlock.LOWER);
                    require(route.includes(turn.rotate(side)) == bottom.includes(side), "rotation");
                }
                for (Mirror mirror : Mirror.values()) {
                    var route = state.mirror(mirror).getValue(CrossingBlock.LOWER);
                    require(route.includes(mirror.mirror(side)) == bottom.includes(side), "mirror");
                }
            }
        }

        /** 前四组从一端供电，后四组换到另一端 */
        void drive(int mask, boolean reverse) {
            int source = 0;
            if (reverse) {
                source = 1;
            }
            setInput(lower.get(source), (mask & 1) != 0, false);
            setInput(upper.get(source), (mask & 2) != 0, red);
        }

        /** 移走真实方块后，线路必须能自行熄灭 */
        private void setInput(Direction side, boolean on, boolean vanilla) {
            BlockState input = Blocks.AIR.defaultBlockState();
            if (on) {
                input = GameBridge.block("sapphire_block").defaultBlockState();
                if (vanilla) {
                    input = Blocks.REDSTONE_BLOCK.defaultBlockState();
                }
            }
            board.put(board.center.relative(side, 3), input);
        }

        /** 上层是红石时，强度从第一格的十五经过交叉点的十三降到末端的十一 */
        void verify(int mask, boolean reverse) {
            boolean lowerOn = (mask & 1) != 0;
            boolean upperOn = (mask & 2) != 0;
            BlockState state = level.getBlockState(board.center);
            require(state.getValue(SapphireWireBlock.POWERED) == lowerOn, "lower");
            int power = 0;
            if (upperOn) {
                power = 15;
                if (red) {
                    power = 13;
                }
            }
            int actual = state.getValue(CrossingBlock.POWER);
            require(actual == power, "top expected " + power + " got " + actual);
            for (Direction side : lower) {
                checkBlue(side, lowerOn);
            }
            if (!red) {
                for (Direction side : upper) {
                    checkBlue(side, upperOn);
                }
                return;
            }
            int end = 1;
            if (reverse) {
                end = 0;
            }
            BlockPos far = board.center.relative(upper.get(end), 2);
            int expected = Math.max(0, power - 2);
            int measured = level.getBlockState(far).getValue(BlockStateProperties.POWER);
            require(measured == expected, "red end expected " + expected + " got " + measured);
            for (Direction side : upper) {
                require(!readsBlue(side), "red to blue " + side);
            }
        }

        /** 普通粉线持有的电平和器件直接读取交叉点的电平必须一致 */
        private void checkBlue(Direction side, boolean expected) {
            BlockPos point = board.center.relative(side, 2);
            require(level.getBlockState(point).getValue(SapphireWireBlock.POWERED) == expected, "wire " + side);
            require(readsBlue(side) == expected, "port " + side);
        }

        /** 从交叉点旁边一格向它的端口读取信号 */
        private boolean readsBlue(Direction side) {
            return SapphireSignal.read(level, board.center.relative(side), side.getOpposite());
        }

        /** 日志记录方向、材料和时间，便于复现邻居更新顺序 */
        private void require(boolean correct, String message) {
            if (!correct) {
                throw new IllegalStateException("Crossing " + bottom + " red=" + red + " tick=" + age + " " + message);
            }
        }
    }
}
