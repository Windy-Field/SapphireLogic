package dev.sapphirelogic.resonance.content.engineering;

import dev.sapphirelogic.resonance.tools.engineering.MachineEntity;
import dev.sapphirelogic.resonance.tools.engineering.StructurePattern;
import dev.sapphirelogic.tools.wire.SapphireSignal;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

/** 机头装在横梁中央。下闸前先检查人和动物，再由上到下依次建立真实挡水面 */
public final class GateUnit extends MachineEntity {
    private static final int TRAVEL = 24;
    private static final StructurePattern FRAME = frame();
    private boolean manual;
    private boolean obstruction;
    private boolean opening = true;
    private long started;
    private float startHeight = 1;
    private int rows = -1;

    /** 木梁两边各两格，下方的立柱之间留三格宽、两格高的通水口 */
    private static StructurePattern frame() {
        StructurePattern shape = new StructurePattern();
        shape.key('P', "sluice_frame");
        shape.row(0, 0, "PP PP");
        shape.row(-1, 0, "P   P");
        shape.row(-2, 0, "P   P");
        return shape;
    }

    /** 控制器未装好前保持收起 */
    public GateUnit(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    /** 信号强制开闸，信号消失后恢复手柄位置 */
    @Override
    public void operate(ServerLevel level, Player player) {
        if (!FRAME.matches(level, worldPosition, front())) {
            tell(player, "gate_frame");
            return;
        }
        if (commanded(level)) {
            tell(player, "signal_open");
            return;
        }
        manual = !manual;
        inspect(level);
        sync(level);
        if (obstruction) {
            tell(player, "gate_blocked");
        } else if (manual) {
            tell(player, "gate_open");
        } else {
            tell(player, "gate_close");
        }
    }

    /** 检查全框和六格通道，缺柱时闸板收回 */
    @Override
    protected void inspect(ServerLevel level) {
        boolean complete = FRAME.matches(level, worldPosition, front());
        boolean powered = commanded(level);
        if (!complete && rows != 0) {
            rows = -1;
        }
        obstruction = complete && !clear(level);
        boolean raise = !complete || manual || powered || obstruction;
        move(level, raise);
        int turn = 0;
        if (raise) {
            turn = 1;
        }
        drive(level, complete, turn);
    }

    /** 在实际闸板离开水面时通水，关闭过程中有人走入则自动退回 */
    @Override
    protected void progress(ServerLevel level) {
        float height = lift(level.getGameTime());
        int target = 0;
        if (height < 0.48F) {
            target = 2;
        } else if (height < 0.96F) {
            target = 1;
        }
        if (target == rows) {
            return;
        }
        if (target > 0 && !clear(level)) {
            move(level, true);
            target = 0;
        }
        for (int row = 1; row <= 2; row = row + 1) {
            for (int x = -1; x <= 1; x = x + 1) {
                BlockPos cell = position(x, row);
                if (!SapphireSignal.loaded(level, cell)) {
                    continue;
                }
                if (row <= target) {
                    GatePanel.close(level, cell, front(), x, row);
                } else {
                    GatePanel.open(level, cell, worldPosition);
                }
            }
        }
        rows = target;
    }

    /** 支持中途反向，依当前高度重新计算剩余行程 */
    private void move(ServerLevel level, boolean raise) {
        if (raise == opening) {
            return;
        }
        startHeight = lift(level.getGameTime());
        started = level.getGameTime();
        opening = raise;
        level.playSound(null, worldPosition, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.36F, 0.82F);
        sync(level);
    }

    /** 开度从零到一，起点和终点平缓减速，客户端使用同一计算 */
    public float lift(double time) {
        float target = 0;
        if (opening) {
            target = 1;
        }
        double distance = Math.abs(target - startHeight);
        double duration = Math.max(1, TRAVEL * distance);
        double fraction = Math.clamp((time - started) / duration, 0.0, 1.0);
        double eased = fraction * fraction * (3 - 2 * fraction);
        return startHeight + (target - startHeight) * (float) eased;
    }

    /** 只接管空气、水和自己的旧闸板，岸边的箱子、船只和生物都不允许被覆盖 */
    private boolean clear(ServerLevel level) {
        for (int row = 1; row <= 2; row = row + 1) {
            for (int x = -1; x <= 1; x = x + 1) {
                BlockPos pos = position(x, row);
                if (!SapphireSignal.loaded(level, pos)) {
                    return false;
                }
                BlockState state = level.getBlockState(pos);
                boolean owned = GatePanel.belongsTo(state, pos, worldPosition);
                // 完好的闸板无需重复落下。只有实际缺失时才重新核对两排
                if (rows >= 0 && owned != (row <= rows)) {
                    rows = -1;
                }
                if (!state.isAir() && !state.is(Blocks.WATER) && !owned) {
                    return false;
                }
            }
        }
        var channel = new AABB(position(-1, 1)).minmax(new AABB(position(1, 2)));
        for (var entity : level.getEntities(null, channel)) {
            if (!entity.isSpectator() && (entity instanceof LivingEntity || entity instanceof AbstractBoat)) {
                return false;
            }
        }
        return true;
    }

    /** 在机壳的朝向下定位闸板，列从负一到一，行自上往下计数 */
    private BlockPos position(int x, int row) {
        return StructurePattern.at(worldPosition, front(), x, -row, 0);
    }

    /** 拆除卷闸机后恢复通水口，未加载侧由挡板本身复核 */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level instanceof ServerLevel server) {
            for (int row = 1; row <= 2; row = row + 1) {
                for (int x = -1; x <= 1; x = x + 1) {
                    BlockPos cell = position(x, row);
                    if (SapphireSignal.loaded(server, cell)) {
                        GatePanel.open(server, cell, worldPosition);
                    }
                }
            }
        }
        super.preRemoveSideEffects(pos, state);
    }

    /** 保存手柄和闸板的运动进度 */
    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putBoolean("Manual", manual);
        output.putBoolean("Opening", opening);
        output.putLong("Started", started);
        output.putFloat("Height", startHeight);
    }

    /** 读入后由首次结构检查接管开关状态 */
    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        manual = input.getBooleanOr("Manual", false);
        opening = input.getBooleanOr("Opening", true);
        started = input.getLongOr("Started", 0);
        startHeight = input.getFloatOr("Height", 1);
        rows = -1;
    }
}
