package dev.sapphirelogic.tools.wire;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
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

/** 一格内的绝缘交叉点，下层是原有蓝晶粉，上层可以铺蓝晶粉或红石粉 */
public final class CrossingBlock extends WirePlatform implements WirePort {
    public static final EnumProperty<WireRoute> LOWER = EnumProperty.create("lower", WireRoute.class);
    public static final EnumProperty<Surface> TOP = EnumProperty.create("top", Surface.class);
    public static final IntegerProperty POWER = BlockStateProperties.POWER;
    private static CrossingBlock crossing;
    private final Block dust;

    /** 这是一种铺线状态，选取方块时仍拿到原来的蓝晶粉 */
    CrossingBlock(BlockBehaviour.Properties properties, Block dust) {
        super(properties);
        this.dust = dust;
        BlockState state = defaultBlockState().setValue(LOWER, WireRoute.NORTH_SOUTH);
        state = state.setValue(TOP, Surface.EMPTY);
        state = state.setValue(SapphireWireBlock.POWERED, false);
        registerDefaultState(state.setValue(POWER, 0));
    }

    /** 在蓝晶粉注册后登记交叉点，不增加独立的物品、配方或创造栏条目 */
    static void initialize() {
        crossing = registerCrossing();
    }

    /** 接线时先保存下层方向，电平由线路网络重新计算 */
    public static BlockState state(WireRoute lower, Surface top) {
        BlockState state = crossing.defaultBlockState().setValue(LOWER, lower);
        return state.setValue(TOP, top);
    }

    /** 掀开最后一层盖板时恢复普通粉线的自动连接 */
    BlockState uncovered(Level level, BlockPos pos) {
        return WireLayout.connect(dust.defaultBlockState(), level, pos);
    }

    /** 蓝晶粉只在自己的两个端口上传递高低电平 */
    @Override
    public boolean connects(BlockState state, Direction face) {
        return bluePort(state, face);
    }

    /** 逻辑门、灯和存储板按接触方向读取本层 */
    @Override
    public boolean outputs(BlockState state, Direction face) {
        return bluePower(state, face);
    }

    /** 相同方向只能属于一层，空着的上层保留走向，不临时改接下层 */
    public static boolean bluePort(BlockState state, Direction face) {
        if (!face.getAxis().isHorizontal()) {
            return false;
        }
        return state.getValue(LOWER).includes(face) || state.getValue(TOP) == Surface.SAPPHIRE;
    }

    /** 下层用原来的开关属性，上层蓝晶粉用零和十五表示关与开 */
    public static boolean bluePower(BlockState state, Direction face) {
        if (state.getValue(LOWER).includes(face)) {
            return state.getValue(SapphireWireBlock.POWERED);
        }
        return bluePort(state, face) && state.getValue(POWER) > 0;
    }

    /** 红石粉只接上层的两个水平端口，爬坡查询没有水平方向 */
    public static boolean redPort(BlockState state, Direction face) {
        if (face == null || !face.getAxis().isHorizontal()) {
            return false;
        }
        return state.getValue(TOP) == Surface.REDSTONE && !state.getValue(LOWER).includes(face);
    }

    /** 只有裸露在盖板上方的蓝晶粉可以使生物触电 */
    public static boolean exposed(BlockState state) {
        return state.getValue(TOP) == Surface.SAPPHIRE && state.getValue(POWER) > 0;
    }

    /** 红石端口向普通器械输出实际强度。蓝晶端口继续使用原来的器械隔离规则 */
    @Override
    public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        Direction face = direction.getOpposite();
        if (redPort(state, face)) {
            return CrossingRedstone.output(state, level, pos, face);
        }
        return SwitchSignals.output(state, level, pos, direction);
    }

    /** 只有铺上红石粉的交叉点能成为原版红石线的邻接元件 */
    @Override
    public boolean isSignalSource(BlockState state) {
        return state.getValue(TOP) == Surface.REDSTONE;
    }

    /** 方块放稳后检查原有支路和新通道 */
    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (!old.is(this)) {
            WireNetwork.updateAround(level, pos);
        }
    }

    /** 每个交叉点只保存一对端口，另一对由它推得 */
    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LOWER, TOP, SapphireWireBlock.POWERED, POWER);
    }

    /** 上层的粉末贴在板面上，选中的仍是同一块盖板 */
    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return WireCover.SHAPE;
    }

    /** 粉线不增加脚下的高度，拆线时玩家也不会上下跳动 */
    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return WireCover.SHAPE;
    }

    /** 交叉点没有独立的物品，铺线和拆线仍使用蓝晶粉 */
    @Override
    public Item asItem() {
        return dust.asItem();
    }

    /** 模板旋转时只改接头，不交换两层的电平 */
    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(LOWER, state.getValue(LOWER).rotate(rotation));
    }

    /** 镜像时同步改变两层的走向 */
    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(LOWER, state.getValue(LOWER).mirror(mirror));
    }

    /** 上层拆掉后，盖板仍把相邻的两条线路分隔开 */
    public enum Surface implements StringRepresentable {
        EMPTY("empty"),
        SAPPHIRE("sapphire"),
        REDSTONE("redstone");

        private final String name;

        /** 模型和掉落表按相同的材料名称匹配 */
        Surface(String name) {
            this.name = name;
        }

        /** 序列化到方块状态 */
        @Override
        public String getSerializedName() {
            return name;
        }
    }
}
