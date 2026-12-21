package dev.sapphirelogic.content.converter;

import dev.sapphirelogic.tools.port.Socket;
import dev.sapphirelogic.tools.port.SocketDevice;
import java.util.List;
import dev.sapphirelogic.tools.converter.ConverterBlock;
import dev.sapphirelogic.tools.converter.SignalBits;
import dev.sapphirelogic.tools.item.PlacedBlockFactory;
import dev.sapphirelogic.tools.wire.SapphireSignal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** 单比特转换器，前端接蓝晶，后端接红石，换向时两种触点位置不动 */
public final class SignalBridge extends ConverterBlock implements SocketDevice {
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 3, 15);

    /** 使用与逻辑门相同尺寸的薄板 */
    private SignalBridge(BlockBehaviour.Properties properties) {
        super(properties);
    }

    /** 蓝端接单线，红端可以用金色总线代替地面红石 */
    @Override
    public List<Socket> sockets(BlockState state) {
        Direction front = state.getValue(FRONT);
        boolean encoding = state.getValue(ENCODING);
        int value = state.getValue(POWER);
        Socket blue = Socket.bit("BIT", encoding, value > 0, front, Socket.top(front, 8, 3, 2.5));
        Socket red = new Socket("BUS", !encoding, Socket.BUS, value, redSide(state), Socket.top(front, 8, 3, 13.5));
        return List.of(blue, red);
    }

    /** 红色触点在背面 */
    @Override
    protected Direction redSide(BlockState state) {
        return state.getValue(FRONT).getOpposite();
    }

    /** 蓝晶线只接蓝色触点 */
    @Override
    public boolean connects(BlockState state, Direction face) {
        return state.getValue(FRONT) == face;
    }

    /** 将接通的蓝晶信号转换成满强度红石 */
    @Override
    protected int encode(Level level, BlockPos pos, BlockState state) {
        if (SapphireSignal.read(level, pos, state.getValue(FRONT))) {
            return SignalBits.MAX;
        }
        return 0;
    }

    /** 红石只要有强度就接通蓝晶线 */
    @Override
    protected boolean decode(BlockState state, Direction face, int strength) {
        return strength > 0;
    }

    /** 选框覆盖底板和两个触点 */
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** 和原版中继器一样需要下方支撑 */
    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return Blocks.REPEATER.defaultBlockState().canSurvive(level, pos);
    }

    /** 支撑拆除后由游戏负责掉落 */
    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks,
                                     BlockPos pos, Direction side, BlockPos next,
                                     BlockState neighbor, RandomSource random) {
        if (side == Direction.DOWN && !canSurvive(state, level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return state;
    }

    /** 供方块清单指定实际放置行为 */
    public static final class Factory implements PlacedBlockFactory {
        /** 从方块配置创建转换器 */
        @Override
        public Block create(BlockBehaviour.Properties properties) {
            return new SignalBridge(properties);
        }
    }
}
