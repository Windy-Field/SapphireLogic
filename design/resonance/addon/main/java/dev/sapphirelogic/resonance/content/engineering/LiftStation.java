package dev.sapphirelogic.resonance.content.engineering;

import dev.sapphirelogic.resonance.tools.engineering.MachineEntity;
import dev.sapphirelogic.resonance.tools.engineering.StructurePattern;
import dev.sapphirelogic.tools.wire.SapphireSignal;
import dev.sapphirelogic.tools.wire.SapphireWireBlock;
import dev.sapphirelogic.tools.wire.WirePort;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

import java.util.List;

/** 空手右键搭乘，潜行右键选层，也可在四个角输入四位地址 */
public final class LiftStation extends MachineEntity {
    private static final int UNSET = Integer.MIN_VALUE;
    // 面向控制器站在外侧，近排左、远排左、远排右、近排右依次是 8、4、2、1
    private static final int[] LATERAL = {-2, -2, 2, 2};
    private static final int[] DEPTH = {0, 4, 4, 0};
    private int legacyHeight = UNSET;
    private boolean high;
    private boolean ready;
    private long runningUntil;
    private int direction;

    /** 新站台优先选择上方最近的一层 */
    public LiftStation(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    /** 没有选择线时用手柄指定目标，有选择线时角点决定楼层 */
    @Override
    public void operate(ServerLevel level, Player player) {
        if (player.isSpectator() || !player.isAlive() || player.level() != level || isRemoved()) {
            return;
        }
        if (!LiftRoute.complete(level, worldPosition, front())) {
            tell(player, "lift_frame");
            return;
        }
        var floors = LiftRoute.floors(level, worldPosition, front());
        if (floors.size() < 2) {
            tell(player, "another_floor");
            return;
        }
        if (floors.size() > LiftRoute.CAPACITY) {
            tell(player, "too_many");
            return;
        }
        int here = floors.indexOf(worldPosition);
        int code = address(level);
        int selection = LiftChoice.selected(player, worldPosition, legacyHeight);
        if (player.isShiftKeyDown()) {
            choose(player, floors, here, code, selection);
            return;
        }
        int next = code;
        if (code == UNSET) {
            next = destination(floors, here, selection);
        }
        if (next >= floors.size()) {
            tell(player, "invalid_floor");
        } else if (next == here) {
            tell(player, "this_floor");
        } else {
            depart(level, player, floors.get(next), next);
        }
    }

    /** 只有站在机头正上方的乘客才响应上升沿，持续通电或读档不会重复发车 */
    @Override
    protected void inspect(ServerLevel level) {
        boolean formed = LiftRoute.complete(level, worldPosition, front());
        boolean input = commanded(level);
        if (ready && formed && input && !high) {
            AABB platform = new AABB(worldPosition.above());
            for (Player actor : level.getEntitiesOfClass(Player.class, platform)) {
                if (actor.blockPosition().equals(worldPosition.above()) && !actor.isSpectator() && !actor.isShiftKeyDown()) {
                    operate(level, actor);
                    break;
                }
            }
        }
        high = input;
        ready = true;
        if (level.getGameTime() >= runningUntil) {
            direction = 0;
        }
        drive(level, formed, direction);
    }

    /** 记住目标的实际高度，临时拆去别的楼层时不会把乘客送错地方 */
    private void choose(Player player, List<BlockPos> floors, int here, int code, int selection) {
        if (code != UNSET) {
            player.sendOverlayMessage(Component.translatable("works.sapphirelogic_resonance.address", code));
            return;
        }
        int next = destination(floors, here, selection);
        if (selection == floors.get(next).getY()) {
            next = (next + 1) % floors.size();
            if (next == here) {
                next = (next + 1) % floors.size();
            }
        }
        selection = floors.get(next).getY();
        LiftChoice.remember(player, worldPosition, selection);
        player.sendOverlayMessage(Component.translatable("works.sapphirelogic_resonance.floor", next, selection));
    }

    /** 未手动指定时优先上行，顶层默认返回上一层 */
    private int destination(List<BlockPos> floors, int here, int selection) {
        if (selection != UNSET) {
            for (int index = 0; index < floors.size(); index = index + 1) {
                if (floors.get(index).getY() == selection && index != here) {
                    return index;
                }
            }
        }
        if (here + 1 < floors.size()) {
            return here + 1;
        }
        return here - 1;
    }

    /** 四个接点隔开摆放，不把相邻两位的蓝晶粉短接。全低电平也是有效地址 */
    private int address(ServerLevel level) {
        int code = 0;
        boolean wired = false;
        for (int bit = 0; bit < LATERAL.length; bit = bit + 1) {
            BlockPos corner = StructurePattern.at(worldPosition, front(), LATERAL[bit], 0, DEPTH[bit]);
            var input = level.getBlockState(corner.above()).getBlock();
            if (input instanceof WirePort || input instanceof SapphireWireBlock) {
                wired = true;
                if (SapphireSignal.read(level, corner, Direction.UP)) {
                    code = code + (8 >> bit);
                }
            }
        }
        if (!wired) {
            return UNSET;
        }
        return code;
    }

    /** 轿厢、乘客与落脚点全部通过检查后再启程 */
    private void depart(ServerLevel level, Player player, BlockPos target, int number) {
        if (player.isPassenger() || player.isSleeping()) {
            return;
        }
        var from = LiftRoute.berth(worldPosition, front());
        var to = LiftRoute.berth(target, front());
        if (LiftRoute.exit(level, target, front()) == null || !LiftRoute.clear(level, from, to)) {
            tell(player, "blocked_shaft");
            return;
        }
        if (LiftRoute.inUse(level, worldPosition, front())) {
            tell(player, "lift_busy");
            return;
        }
        int duration = LiftCar.launch(level, worldPosition, target, front(), player);
        if (duration > 0) {
            int turn = Integer.compare(target.getY(), worldPosition.getY());
            wind(level, turn, duration);
            if (level.getBlockEntity(target) instanceof LiftStation other) {
                other.wind(level, turn, duration);
            }
            player.sendOverlayMessage(Component.translatable("works.sapphirelogic_resonance.depart", number));
        }
    }

    /** 两端卷筒同时启停，超时保护负责处理意外消失的吊篮 */
    void wind(ServerLevel level, int turn, int duration) {
        direction = turn;
        runningUntil = level.getGameTime() + duration;
        drive(level, LiftRoute.complete(level, worldPosition, front()), direction);
    }

    /** 保存手动选择的目标层，电路地址随每次出发重新读取 */
    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (legacyHeight != UNSET) {
            output.putInt("SelectedHeight", legacyHeight);
        }
        output.putLong("RunningUntil", runningUntil);
        output.putInt("TravelDirection", direction);
    }

    /** 载入后先读取一次当前电平，防止原本持续的信号被误判为新脉冲 */
    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        legacyHeight = input.getIntOr("SelectedHeight", UNSET);
        runningUntil = input.getLongOr("RunningUntil", 0);
        direction = input.getIntOr("TravelDirection", 0);
        ready = false;
    }
}
