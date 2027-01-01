package dev.sapphirelogic.resonance.content.engineering;

import dev.sapphirelogic.tools.wire.SapphireSignal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.FluidState;

/** 只检查水斗扫过的圆形空间。相同尺寸的水轮共用各列高度，不逐格重复计算圆周 */
final class WheelChannel {
    static final WheelChannel SMALL = new WheelChannel(1, 0, 8);
    static final WheelChannel LARGE = new WheelChannel(6, 1, 32);

    private static final double MIN_TORQUE = 0.25;
    private final int radius;
    private final int halfDepth;
    private final int[] reach;
    private final int rimSquared;
    final int output;

    /** 先按每列最靠近轴心的边确定高度，水轮外部的墙角不会挡住水斗 */
    private WheelChannel(int radius, int halfDepth, int output) {
        this.radius = radius;
        this.halfDepth = halfDepth;
        this.output = output;
        this.rimSquared = (radius - 1) * (radius - 1);
        reach = new int[radius + 1];
        for (int column = 0; column <= radius; column = column + 1) {
            double edge = Math.max(0, column - 0.5);
            for (int y = 1; y <= radius; y = y + 1) {
                double high = y - 0.5;
                if (edge * edge + high * high < radius * radius) {
                    reach[column] = y;
                }
            }
        }
    }

    /** 空间被占用和没有净水流需要不同的提示 */
    enum Flow {
        BLOCKED(false, 0), STILL(true, 0), FORWARD(true, 1), BACKWARD(true, -1);

        final boolean clear;
        final int direction;

        /** 空间被挡住时轮子也会停，但提示要和水流抵消区分开 */
        Flow(boolean clear, int direction) {
            this.clear = clear;
            this.direction = direction;
        }
    }

    /** 同一竖列只查询一次已加载区块，空气格不再额外读取流体 */
    Flow measure(ServerLevel level, BlockPos axle, Direction facing) {
        Direction across = facing.getClockWise();
        var cursor = new BlockPos.MutableBlockPos();
        double torque = 0;
        for (int depth = -halfDepth; depth <= halfDepth; depth = depth + 1) {
            for (int offset = -radius; offset <= radius; offset = offset + 1) {
                int x = axle.getX() + across.getStepX() * offset + facing.getStepX() * depth;
                int z = axle.getZ() + across.getStepZ() * offset + facing.getStepZ() * depth;
                int chunkX = SectionPos.blockToSectionCoord(x);
                int chunkZ = SectionPos.blockToSectionCoord(z);
                var chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);
                if (chunk == null) {
                    return Flow.BLOCKED;
                }
                int height = reach[Math.abs(offset)];
                for (int rise = -height; rise <= height; rise = rise + 1) {
                    if (offset == 0 && rise == 0) {
                        continue;
                    }
                    cursor.set(x, axle.getY() + rise, z);
                    var state = chunk.getBlockState(cursor);
                    if (state.isAir()) {
                        continue;
                    }
                    if (!state.is(Blocks.WATER)) {
                        return Flow.BLOCKED;
                    }
                    if (offset * offset + rise * rise >= rimSquared) {
                        torque = torque + contribution(level, axle, cursor, state.getFluidState(), facing);
                    }
                }
            }
        }
        if (Math.abs(torque) <= MIN_TORQUE) {
            return Flow.STILL;
        }
        if (torque > 0) {
            return Flow.FORWARD;
        }
        return Flow.BACKWARD;
    }

    /** 原版计算流向时需要相邻水格，跨边界先确认邻区块存在 */
    private double contribution(ServerLevel level, BlockPos axle, BlockPos pos, FluidState water, Direction front) {
        if (water.isSource()) {
            return 0;
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (!SapphireSignal.loaded(level, pos.relative(side))) {
                return 0;
            }
        }
        var flow = water.getFlow(level, pos);
        double downhill = flow.y;
        if (water.isFalling()) {
            downhill = -1;
        }

        // 只取力矩沿轮轴的分量，两侧相同的反向水流会互相抵消
        int rise = pos.getY() - axle.getY();
        if (front.getAxis() == Direction.Axis.X) {
            return rise * flow.z - (pos.getZ() - axle.getZ()) * downhill;
        }
        return (pos.getX() - axle.getX()) * downhill - rise * flow.x;
    }
}
