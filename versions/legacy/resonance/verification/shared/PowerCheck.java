package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.tools.power.PowerBuffer;
import dev.sapphirelogic.resonance.tools.power.PowerUnit;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.server.level.ServerLevel;
import team.reborn.energy.api.EnergyStorage;
import team.reborn.energy.api.EnergyStorageUtil;

/** 在两台已放置的机器上使用外部线缆能查询到的接口，检查限流和事务回滚 */
final class PowerCheck {
    /** 先模拟一次取消的传输，再在同一游戏刻提交两次 */
    static void exchange(ServerLevel level, PowerUnit dynamo, PowerUnit motor) {
        EnergyStorage source = rear(level, dynamo);
        EnergyStorage sink = rear(level, motor);
        long limit = PowerBuffer.GRID_LIMIT;
        long charge = 2 * limit;
        if (dynamo.buffer().generate(charge) != charge) {
            throw new IllegalStateException("测试发电机没有得到预期电量");
        }
        try (Transaction trial = Transaction.openOuter()) {
            long offered = source.extract(charge, trial);
            if (offered != limit || sink.insert(offered, trial) != limit) {
                throw new IllegalStateException("模拟传输没有按单刻额度结算");
            }
        }
        if (source.getAmount() != charge || sink.getAmount() != 0) {
            throw new IllegalStateException("取消传输后仍然扣电");
        }
        long first = EnergyStorageUtil.move(source, sink, charge, null);
        long next = EnergyStorageUtil.move(source, sink, charge, null);
        if (first != limit || next != 0 || source.getAmount() != limit || sink.getAmount() != limit) {
            throw new IllegalStateException("重复访问导致电量丢失或超过上限");
        }
        System.out.println("PORT POWER committed=" + first + " repeated=" + next);
    }

    /** 真实的查询必须走背面铜口，机器正面不接受电网接入 */
    private static EnergyStorage rear(ServerLevel level, PowerUnit unit) {
        var point = unit.getBlockPos();
        var front = unit.front();
        EnergyStorage port = EnergyStorage.SIDED.find(level, point, front.getOpposite());
        if (port == null || EnergyStorage.SIDED.find(level, point, front) != null) {
            throw new IllegalStateException("能源接口的朝向不正确 " + point);
        }
        return port;
    }
}
