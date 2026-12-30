package dev.sapphirelogic.resonance.content.power;

import dev.sapphirelogic.resonance.tools.engineering.MachineBlock;
import dev.sapphirelogic.resonance.tools.engineering.ShaftLoads;
import dev.sapphirelogic.resonance.tools.engineering.Transmission;
import dev.sapphirelogic.resonance.tools.power.PowerBuffer;
import dev.sapphirelogic.resonance.tools.power.PowerUnit;
import dev.sapphirelogic.tools.wire.SapphireSignal;
import net.fabricmc.fabric.api.lookup.v1.block.BlockApiCache;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import team.reborn.energy.api.EnergyStorage;
import team.reborn.energy.api.EnergyStorageUtil;

/** 转速只控制转子，发电量由水轮实际分给本机的功率决定 */
public final class DynamoUnit extends PowerUnit implements ShaftLoads.Load {
    private boolean paused;
    private BlockApiCache<EnergyStorage, Direction> outlet;

    /** 新机默认没有电量 */
    DynamoUnit(BlockPos pos, BlockState state) {
        super(pos, state, PowerBuffer.Mode.SOURCE);
    }

    /** 顶面和底面均可接停止信号，制动不影响同轴其他设备 */
    @Override
    protected void inspect(ServerLevel level) {
        var destination = worldPosition.relative(front().getOpposite());
        if (outlet == null || !outlet.getPos().equals(destination)) {
            outlet = BlockApiCache.create(EnergyStorage.SIDED, level, destination);
        }
        var axis = front().getClockWise().getAxis();
        var shaft = Transmission.at(level, worldPosition, axis);
        paused = control(level);
        int direction = shaft.direction();
        if (paused) {
            direction = 0;
        }
        rotate(level, shaft.connected() && !shaft.opposed(), direction);
    }

    /** 空转的电动机不会主动送来功率，储满后其他发电机可用余量 */
    @Override
    public boolean needsPower() {
        return stage() >= MachineBlock.FORWARD && !paused && buffer().stored() < PowerBuffer.CAPACITY;
    }

    /** 发电以本次真正存下的数值为准 */
    @Override
    public int offer(int available) {
        if (!needsPower()) {
            return 0;
        }
        int gained = (int) buffer().generate(available);
        converted(gained);
        return gained;
    }

    /** 储能可在停水后继续输出，只有背面的铜口会主动送电 */
    @Override
    protected void work(ServerLevel level) {
        if (outlet == null || buffer().stored() == 0) {
            return;
        }
        // 原版世界通知会让接口缓存失效，拆掉或更换电线后不会继续使用旧端口
        BlockPos neighbor = outlet.getPos();
        if (!SapphireSignal.loaded(level, neighbor) || level.isEmptyBlock(neighbor)) {
            return;
        }
        EnergyStorage destination = outlet.find(front());
        if (destination != null && destination.supportsInsertion()) {
            EnergyStorageUtil.move(buffer().socket(), destination, PowerBuffer.GRID_LIMIT, null);
        }
    }
}
