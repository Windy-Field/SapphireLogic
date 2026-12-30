package dev.sapphirelogic.resonance.tools.power;

import dev.sapphirelogic.resonance.tools.engineering.MachineBlock;
import dev.sapphirelogic.resonance.tools.engineering.MachineEntity;
import dev.sapphirelogic.tools.wire.SapphireSignal;
import dev.sapphirelogic.tools.wire.WireNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import team.reborn.energy.api.EnergyStorage;
import team.reborn.energy.api.EnergyStorageUtil;

/** 两种机电装置共用储能、读数、控制端和物品充放电，传动方式由各自机型决定 */
public abstract class PowerUnit extends MachineEntity {
    private static final int METER_TICKS = 4;
    private final PowerBuffer buffer;
    private int indicated;
    private int load;
    private long recentTransfer;
    private long intervalStart;

    /** 储量属于当前方块，输入和输出方向在机器创建时确定 */
    protected PowerUnit(BlockPos pos, BlockState state, PowerBuffer.Mode mode) {
        super(pos, state);
        buffer = new PowerBuffer(this, mode);
    }

    /** 返回同一个储能仓，机内工作、电池与外部线缆共享电量 */
    public final PowerBuffer buffer() {
        return buffer;
    }

    /** 空手查看存量和最近一段时间的平均发电或用电速度 */
    @Override
    public void operate(ServerLevel level, Player player) {
        if (player.isShiftKeyDown()) {
            if (buffer.hand().supportsExtraction()) {
                tell(player, "dynamo_ports");
            } else {
                tell(player, "motor_ports");
            }
            return;
        }
        var message = Component.translatable("works.sapphirelogic_resonance.meter",
                buffer.stored(), PowerBuffer.CAPACITY, load);
        player.sendOverlayMessage(message);
    }

    /** 电池插拔是一笔原子转移，任一侧拒收都不会扣电 */
    public final void exchange(Player player, EnergyStorage held) {
        EnergyStorage device = buffer.hand();
        long moved;
        if (device.supportsExtraction()) {
            moved = EnergyStorageUtil.move(device, held, PowerBuffer.CAPACITY, null);
        } else {
            moved = EnergyStorageUtil.move(held, device, PowerBuffer.CAPACITY, null);
        }
        var message = Component.translatable("works.sapphirelogic_resonance.battery", held.getAmount(), held.getCapacity());
        if (moved == 0) {
            message = Component.translatable("works.sapphirelogic_resonance.no_transfer", buffer.stored(), held.getAmount());
        }
        player.sendOverlayMessage(message);
    }

    /** 储量决定表盘，实际负载决定晶体亮度 */
    public final int meter() {
        return buffer.comparator();
    }

    /** 服务器按短时间窗口更新负载，客户端只需要一个小整数 */
    public final int load() {
        return load;
    }

    /** 控制线只走顶面或底面，输入与正面指示灯互不回读 */
    protected final boolean control(ServerLevel level) {
        return powered(level, Direction.UP) || powered(level, Direction.DOWN);
    }

    /** 红石与蓝晶只作为两个独立的开关输入，不在机内互转 */
    private boolean powered(ServerLevel level, Direction side) {
        BlockPos pos = worldPosition.relative(side);
        if (!SapphireSignal.loaded(level, pos)) {
            return false;
        }
        return SapphireSignal.read(level, worldPosition, side) || level.getSignal(pos, side) > 0;
    }

    /** 只有指示灯翻转时才唤醒蓝晶线路，连续旋转不产生脉冲 */
    protected final void rotate(ServerLevel level, boolean formed, int direction) {
        boolean turning = stage() >= MachineBlock.FORWARD;
        drive(level, formed, direction);
        if (turning != (stage() >= MachineBlock.FORWARD)) {
            WireNetwork.updateAround(level, worldPosition);
        }
    }

    /** 记录实际转换的能量，不能把空转速度误当作发电量 */
    protected final void converted(long amount) {
        recentTransfer = recentTransfer + amount;
        changedEnergy();
    }

    /** 只标记区块需要保存，外部事务提交时不在回调里触发新的传输 */
    final void changedEnergy() {
        if (level instanceof ServerLevel server && !isRemoved()) {
            server.getChunkAt(worldPosition).markUnsaved();
        }
    }

    /** 每四刻结算平均转换速度，电量跨过比较器刻度时才发邻居更新 */
    @Override
    protected final void progress(ServerLevel level) {
        work(level);
        long now = level.getGameTime();
        if (intervalStart == 0) {
            intervalStart = now - 1;
        }
        int previous = load;
        if (now - intervalStart >= METER_TICKS) {
            load = (int) Math.round((double) recentTransfer / (now - intervalStart));
            intervalStart = now;
            recentTransfer = 0;
        }
        int scale = meter();
        boolean changed = scale != indicated;
        if (changed) {
            indicated = scale;
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
        if (changed || previous != load) {
            sync(level);
        }
    }

    /** 发电机主动向外推送，电动机从本机储量扣电 */
    protected abstract void work(ServerLevel level);

    /** 保存实际电量和最后一帧的负载指示 */
    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putLong("Energy", buffer.stored());
        output.putInt("Load", load);
    }

    /** 时间窗口从当前加载时刻重新计数，不做离线发电 */
    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        buffer.restore(input.getLongOr("Energy", 0));
        load = input.getIntOr("Load", 0);
        indicated = meter();
        intervalStart = 0;
        recentTransfer = 0;
    }
}
