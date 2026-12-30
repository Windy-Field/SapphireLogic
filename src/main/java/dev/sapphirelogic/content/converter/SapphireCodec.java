package dev.sapphirelogic.content.converter;

import dev.sapphirelogic.tools.converter.ConverterBlock;
import dev.sapphirelogic.tools.converter.SignalBits;
import dev.sapphirelogic.tools.item.PlacedBlockFactory;
import dev.sapphirelogic.tools.wire.SapphireSignal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** 一格大小的四位编译码器，底面接红石或四位接线柱，四周各有一个蓝晶端口 */
public final class SapphireCodec extends ConverterBlock {
    /** 完整方块使用默认碰撞箱 */
    private SapphireCodec(BlockBehaviour.Properties properties) {
        super(properties);
    }

    /** 底部共用一个数值口，接红石或四位接线柱 */
    @Override
    public Direction redSide(BlockState state) {
        return Direction.DOWN;
    }

    /** 所有水平面都可以接入独立蓝晶线 */
    @Override
    public boolean connects(BlockState state, Direction face) {
        return face.getAxis().isHorizontal();
    }

    /** 从正面开始顺时针扫描，累加通电端口的位权 */
    @Override
    protected int encode(Level level, BlockPos pos, BlockState state) {
        Direction side = state.getValue(FRONT);
        int value = 0;
        for (int turn = 0; turn < SignalBits.PORTS; turn = turn + 1) {
            if (SapphireSignal.read(level, pos, side)) {
                value = value + SignalBits.weight(turn);
            }
            side = side.getClockWise();
        }
        return value;
    }

    /** 方块旋转后，仍按端口标出的数字取出对应的一位 */
    @Override
    protected boolean decode(BlockState state, Direction face, int strength) {
        Direction side = state.getValue(FRONT);
        for (int turn = 0; turn < SignalBits.PORTS; turn = turn + 1) {
            if (face == side) {
                return SignalBits.active(strength, SignalBits.weight(turn));
            }
            side = side.getClockWise();
        }
        return false;
    }

    /** 延迟到游戏注册阶段再创建方块 */
    public static final class Factory implements PlacedBlockFactory {
        /** 从方块配置创建编译码器 */
        @Override
        public Block create(BlockBehaviour.Properties properties) {
            return new SapphireCodec(properties);
        }
    }
}
