package dev.sapphirelogic.resonance.tools.engineering;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** 用轴向决定动力能否穿过本格，平行相邻的两条轴不会互相带动 */
public class AxleBlock extends MachineBlock {
    private static final VoxelShape EAST_WEST = Block.box(0, 4, 4, 16, 12, 12);
    private static final VoxelShape NORTH_SOUTH = Block.box(4, 4, 0, 12, 12, 16);

    /** 水轮提供转矩，传动轴只传递，工作机从侧面取力 */
    public enum Coupling {
        DRIVER, SHAFT, SIDE, SIDE_DRIVER
    }

    private final Coupling coupling;

    /** 由各个机器模块指定轴承位置 */
    public AxleBlock(MachineModule owner, BlockBehaviour.Properties properties, Coupling coupling) {
        super(owner, properties);
        this.coupling = coupling;
    }

    /** 磨坊和电机的轴贯通左右两侧，水轮和轴杆的轴线穿过前后端 */
    public Direction.Axis axis(BlockState state) {
        Direction front = state.getValue(FRONT);
        if (throughSides()) {
            return front.getClockWise().getAxis();
        }
        return front.getAxis();
    }

    /** 带正面仪表的机箱在两侧接轴，中央始终保留完整外壳 */
    private boolean throughSides() {
        return coupling == Coupling.SIDE || coupling == Coupling.SIDE_DRIVER;
    }

    /** 水轮能在空闲轴端接入制动线，工作机从前后和上下读取信号 */
    @Override
    public boolean connects(BlockState state, Direction side) {
        if (coupling == Coupling.DRIVER) {
            return side.getAxis() == axis(state);
        }
        return throughSides() && side.getAxis() != axis(state);
    }

    /** 轴线追踪到动力源为止，避免从中间的机器反推产生虚假动力 */
    public boolean drives() {
        return coupling == Coupling.DRIVER || coupling == Coupling.SIDE_DRIVER;
    }

    /** 接上新轴或换向后刷新同轴的设备，单纯启停不重复遍历 */
    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        super.onPlace(state, level, pos, old, moved);
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        if (old.is(this) && axis(old) == axis(state)) {
            return;
        }
        if (old.is(this)) {
            Transmission.changed(server, pos, axis(old));
        }
        Transmission.changed(server, pos, axis(state));
    }

    /** 拆轴后从断口同时通知两边，下一刻就会丢弃旧接入点 */
    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        super.affectNeighborsAfterRemoval(state, level, pos, moved);
        Transmission.changed(level, pos, axis(state));
    }

    /** 轴杆的碰撞和选框与轴承位置一致，工作机仍按完整机箱处理 */
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (throughSides()) {
            return super.getShape(state, level, pos, context);
        }
        if (axis(state) == Direction.Axis.X) {
            return EAST_WEST;
        }
        return NORTH_SOUTH;
    }
}
