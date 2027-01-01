package dev.sapphirelogic.resonance.tools.combat;

import dev.sapphirelogic.content.machine.ReaderBlock;
import dev.sapphirelogic.resonance.content.engineering.LiftCar;
import dev.sapphirelogic.tools.signal.SapphireButton;
import dev.sapphirelogic.tools.wire.SapphireSignal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/** 以原生守卫脚下的格子为原点，将图纸上的报台、喇叭、值班室随整座站台一起旋转 */
public final class StationLayout {
    public static final int DESK = 22;
    public static final int LIFT = 17;
    public static final int LIFT_ROW = 6;
    public static final int RISE = 5;
    public static final int BALCONY = 16;
    private static final int BERTH = 10;
    private static final int BUTTON_ROW = 2;
    private static final int CENTER_ROW = -14;
    public static final int CENTER_EDGE = -8;
    private static final int CENTER_BERTH = -2;
    // 零号留在下层，从高台内沿可以打到抬起的核心
    public static final int BERTH_ROW = 3;
    private static final int OUTPUT_ROW = -3;
    public static final int OFFICE_ROW = -19;
    private static final int OFFICE_ENTRY = -16;
    private static final int BACK_LIMIT = -3;
    public static final int LIMIT_X = 29;
    public static final int LIMIT_Z = 23;
    public static final int TOP = RISE + 3;
    private final BlockPos center;
    private final Rotation rotation;
    private final Direction south;

    /** 只保存几何位置，区块未加载时不读取里面的线路 */
    public StationLayout(BlockPos center, Rotation rotation) {
        this.center = center.immutable();
        this.rotation = rotation;
        south = rotation.rotate(Direction.SOUTH);
    }

    /** 将站台地面的局部坐标换成真实方块坐标 */
    public BlockPos at(int east, int forward) {
        BlockPos offset = new BlockPos(east, 0, forward);
        return center.offset(offset.rotate(rotation));
    }

    /** 高台上方的发报按钮和喇叭都比中央检修通道高五格 */
    public BlockPos upper(int east, int row) {
        return at(east, row).above(RISE);
    }

    /** 零号沿两座高台之间的检修通道接近发报位置 */
    public Vec3 berth(StationSignal signal) {
        // 抛钩前回到原点，给斜向抬起的腕座留出高桥下面的净空
        if (signal == StationSignal.SILENT) {
            return Vec3.atBottomCenterOf(center);
        }
        if (signal == StationSignal.R) {
            return Vec3.atBottomCenterOf(at(0, CENTER_BERTH));
        }
        int side = 0;
        if (signal == StationSignal.D) {
            side = -BERTH;
        } else if (signal == StationSignal.U) {
            side = BERTH;
        }
        return Vec3.atBottomCenterOf(at(side, BERTH_ROW));
    }

    /** 高桥横跨站台，沿桥身预判可以避开两格厚的桥板 */
    public Vec3 alongBridge() {
        Direction east = south.getCounterClockWise();
        return new Vec3(east.getStepX(), 0, east.getStepZ());
    }

    /** 求救阶段沿下层检修通道追向最近的投影位置，避免撞上桥墩或堵住办公室 */
    public Vec3 pursuit(BlockPos target) {
        int column = Math.clamp(east(target), -BERTH, BERTH);
        int row = Math.clamp(forward(target), BACK_LIMIT, BERTH_ROW);
        return Vec3.atBottomCenterOf(at(column, row));
    }

    /** 三座报台都从最后一格汇流线读电平，不根据按钮直接推断答案 */
    public boolean powered(ServerLevel level, StationSignal input) {
        BlockPos lamp = upper(column(input), row(input) + OUTPUT_ROW);
        return SapphireSignal.read(level, lamp, south);
    }

    /** 用读头位置划分完整的八拍，纸带内容仍从末端电线采样 */
    public int readerHead(ServerLevel level) {
        var state = level.getBlockState(at(-2, OFFICE_ROW));
        if (!(state.getBlock() instanceof ReaderBlock) || !state.getValue(ReaderBlock.LOADED)) {
            return -1;
        }
        return state.getValue(ReaderBlock.HEAD);
    }

    /** 办公室只从独立的读带机接收回执，同为 R 的高台按钮无法替代纸带 */
    public boolean readerPowered(ServerLevel level) {
        return SapphireSignal.read(level, at(-2, OFFICE_ROW - 2), south);
    }

    /** 每座站台的金座按钮都保留在图纸上的真实位置 */
    public BlockPos button(StationSignal signal) {
        return upper(column(signal), buttonRow(signal));
    }

    /** 只认实体蓝晶按钮，普通方块和已经卸载的接头不会发出新请求 */
    public boolean pressed(ServerLevel level, StationSignal input) {
        BlockPos pos = button(input);
        if (!SapphireSignal.loaded(level, pos)) {
            return false;
        }
        var state = level.getBlockState(pos);
        return state.getBlock() instanceof SapphireButton && state.getValue(BlockStateProperties.POWERED);
    }

    /** 报台的两端都在模拟范围内才允许接收，避免把区块缺失解释成断电 */
    public boolean ready(ServerLevel level) {
        for (StationSignal call : StationSignal.CALLS) {
            for (int offset : new int[]{-6, 6}) {
                int column = column(call) + offset;
                if (!SapphireSignal.loaded(level, upper(column, buttonRow(call) + 2))) {
                    return false;
                }
                if (!SapphireSignal.loaded(level, upper(column, row(call) + OUTPUT_ROW))) {
                    return false;
                }
            }
        }
        return SapphireSignal.loaded(level, at(-2, OFFICE_ROW - 2));
    }

    /** 取得该格相对于站台原点的横向位置 */
    public int east(BlockPos pos) {
        Direction right = south.getCounterClockWise();
        return (pos.getX() - center.getX()) * right.getStepX() + (pos.getZ() - center.getZ()) * right.getStepZ();
    }

    /** 取得该格沿着入口方向的距离 */
    public int forward(BlockPos pos) {
        return (pos.getX() - center.getX()) * south.getStepX() + (pos.getZ() - center.getZ()) * south.getStepZ();
    }

    /** 值班室允许安全看书和操作读带机 */
    public boolean sheltered(BlockPos pos) {
        int height = pos.getY() - center.getY();
        return height < RISE && Math.abs(east(pos)) <= 11 && forward(pos) < OFFICE_ENTRY;
    }

    /** 值班室和吊篮里的队友可以留在参战名单中，但不能替其他人吸引攻击 */
    public boolean onFoot(ServerPlayer player) {
        return onDeck(player.blockPosition()) && !(player.getVehicle() instanceof LiftCar);
    }

    /** 只让活动站台和场内玩家成为爆破目标 */
    public boolean onDeck(BlockPos pos) {
        return Math.abs(east(pos)) <= LIMIT_X && Math.abs(forward(pos)) <= LIMIT_Z && !sheltered(pos);
    }

    /** 站在入口望向后厅，左 D、中 R、右 U */
    public static int column(StationSignal input) {
        if (input == StationSignal.D) {
            return -DESK;
        }
        if (input == StationSignal.U) {
            return DESK;
        }
        return 0;
    }

    /** 操作位置相对于站台轴心的前后距离 */
    public static int buttonRow(StationSignal input) {
        return row(input) + BUTTON_ROW;
    }

    /** 中间报台在值班室上方，左右两座处在同一排 */
    private static int row(StationSignal input) {
        if (input == StationSignal.R) {
            return CENTER_ROW;
        }
        return 0;
    }
}
