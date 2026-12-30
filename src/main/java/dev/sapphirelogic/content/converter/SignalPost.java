package dev.sapphirelogic.content.converter;

import dev.sapphirelogic.tools.item.PlacedBlockFactory;
import dev.sapphirelogic.tools.wire.PostControls;
import dev.sapphirelogic.tools.wire.PostMode;
import dev.sapphirelogic.tools.wire.PostPlatform;
import dev.sapphirelogic.tools.wire.PostRoute;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** 只有端头能够接入粉线，柱身不会从侧面漏出信号 */
public final class SignalPost extends PostPlatform {
    public static final EnumProperty<PostRoute> ROUTE = EnumProperty.create("route", PostRoute.class);
    public static final IntegerProperty VALUE = BlockStateProperties.POWER;

    /** 默认直通，放进世界时再按相邻的接头确定走向 */
    private SignalPost(BlockBehaviour.Properties settings) {
        super(settings);
        BlockState state = defaultBlockState().setValue(ROUTE, PostRoute.NORTH_SOUTH);
        state = state.setValue(PostMode.MODE, PostMode.BUS).setValue(PostMode.FIRST, false);
        registerDefaultState(state.setValue(VALUE, 0));
    }

    /** 在已经对准的两个接头之间补线时，自动接直线或弯头 */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        PostRoute route = PostControls.placement(context);
        return defaultBlockState().setValue(ROUTE, route);
    }

    /** 在蓝晶端头显示接入的粉线，侧面和背面没有同色触点 */
    @Override
    public boolean connects(BlockState state, Direction face) {
        return PostMode.at(state, face).blue();
    }

    /** 蓝晶输出只有开与关，不能从输入端反向给粉线供电 */
    @Override
    public boolean outputs(BlockState state, Direction face) {
        return PostMode.at(state, face) == PostMode.BLUE_OUT && state.getValue(VALUE) != 0;
    }

    /** 柱身保持绝缘，只有选为红石输出的接头是原版信号源 */
    @Override
    public boolean isSignalSource(BlockState state) {
        return state.getValue(PostMode.MODE) == PostMode.RED_OUT;
    }

    /** 原版从接收方朝电源查询，接头必须正对接收方 */
    @Override
    public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        if (PostMode.at(state, direction.getOpposite()) == PostMode.RED_OUT) {
            return state.getValue(VALUE);
        }
        return 0;
    }

    /** 编译码器只读取朝向自己且没有改成粉线口的一端 */
    public static int read(BlockState state, Direction side) {
        if (state.getValue(ROUTE).has(side) && PostMode.at(state, side) == PostMode.BUS) {
            return state.getValue(VALUE);
        }
        return 0;
    }

    /** 渲染、存档和区块同步都使用原版的方块状态 */
    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ROUTE, VALUE, PostMode.MODE, PostMode.FIRST);
    }

    /** 选框和碰撞箱随柱身转弯，四个位权数字不用单独占格 */
    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(ROUTE).shape;
    }

    /** 结构旋转时同时旋转两个接头 */
    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        PostRoute route = state.getValue(ROUTE);
        PostRoute turned = PostRoute.between(rotation.rotate(route.first), rotation.rotate(route.second));
        return transform(state, turned, rotation.rotate(PostMode.tip(state)));
    }

    /** 镜像改变路线方向，四位数值的顺序保持不变 */
    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        PostRoute route = state.getValue(ROUTE);
        PostRoute reflected = PostRoute.between(mirror.mirror(route.first), mirror.mirror(route.second));
        return transform(state, reflected, mirror.mirror(PostMode.tip(state)));
    }

    /** 转弯和镜像可能调换路线名中两面的先后，外接端仍应跟随原来的面 */
    private BlockState transform(BlockState state, PostRoute route, Direction tip) {
        boolean first = state.getValue(PostMode.MODE) != PostMode.BUS && route.first == tip;
        return state.setValue(ROUTE, route).setValue(PostMode.FIRST, first);
    }

    /** 等注册表准备好以后再创建方块 */
    public static final class Factory implements PlacedBlockFactory {
        /** 采用清单中的材质和采集属性 */
        @Override
        public Block create(BlockBehaviour.Properties settings) {
            return new SignalPost(settings);
        }
    }
}
