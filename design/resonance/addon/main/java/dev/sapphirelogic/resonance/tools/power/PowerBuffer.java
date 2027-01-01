package dev.sapphirelogic.resonance.tools.power;

import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import dev.sapphirelogic.tools.wire.SapphireSignal;
import net.minecraft.server.level.ServerLevel;
import team.reborn.energy.api.EnergyStorage;

/** 外部电网和手持电池共用一份电量。试探性传输撤销时，同时退还本刻的传输额度 */
public final class PowerBuffer extends SnapshotParticipant<PowerBuffer.Balance> {
    public static final long CAPACITY = 16000;
    public static final long GRID_LIMIT = 32;

    /** 发电机只能向外送电，电动机只能从接口收电 */
    public enum Mode {
        SOURCE, SINK
    }

    /** 一次事务开始前的电量和网口用量 */
    static final class Balance {
        private final long stored;
        private final long tick;
        private final long used;

        /** 同时记下剩余电量、当前游戏刻和网口用量，任何一步失败都能完整回退 */
        Balance(long stored, long tick, long used) {
            this.stored = stored;
            this.tick = tick;
            this.used = used;
        }
    }

    private final PowerUnit owner;
    private final Mode mode;
    private final EnergyStorage socket = new Port(true);
    private final EnergyStorage hand = new Port(false);
    private long stored;
    private long tick = Long.MIN_VALUE;
    private long used;

    /** 用所在机器的时钟计算限流，不把不同区块的机器放进一张全局表 */
    PowerBuffer(PowerUnit owner, Mode mode) {
        this.owner = owner;
        this.mode = mode;
    }

    /** 线缆和相邻设备只能使用限流的铜接口 */
    public EnergyStorage socket() {
        return socket;
    }

    /** 玩家接触电池时允许整批装卸，仍遵循电池自己的充放电上限 */
    EnergyStorage hand() {
        return hand;
    }

    /** 返回机身中实际存下的电量 */
    public long stored() {
        return stored;
    }

    /** 读档时把过时的数值限制在当前容量内 */
    void restore(long amount) {
        stored = Math.clamp(amount, 0L, CAPACITY);
    }

    /** 水轮供电最多填满当前缓存，电量不能溢出 */
    public long generate(long amount) {
        if (mode != Mode.SOURCE || amount <= 0) {
            return 0;
        }
        long gained = Math.min(amount, CAPACITY - stored);
        stored = stored + gained;
        return gained;
    }

    /** 电动机每次启动前先付清一刻耗电，电量不足时保留余电 */
    public boolean consume(long amount) {
        if (mode != Mode.SINK || amount <= 0 || amount > stored) {
            return false;
        }
        stored = stored - amount;
        return true;
    }

    /** 比较器的第一格代表非空，最后一格只在充满后亮起 */
    int comparator() {
        if (stored == 0) {
            return 0;
        }
        return 1 + (int) (stored * 14 / CAPACITY);
    }

    /** Fabric 可能先模拟一次，再在真正传电时重新调用 */
    @Override
    protected Balance createSnapshot() {
        return new Balance(stored, tick, used);
    }

    /** 任何一端取消事务时复原全部变化 */
    @Override
    protected void readSnapshot(Balance value) {
        stored = value.stored;
        tick = value.tick;
        used = value.used;
    }

    /** 只有双方提交后才把变化写入区块，试探不会触发比较器 */
    @Override
    protected void onFinalCommit() {
        owner.changedEnergy();
    }

    /** 同一电池仓的两种访问方式只在限流规则上有区别 */
    private final class Port implements EnergyStorage {
        private final boolean limited;

        /** 电网按游戏刻限流，手持物的上限由物品本身决定 */
        Port(boolean limited) {
            this.limited = limited;
        }

        /** 接收端才能放入电能 */
        @Override
        public boolean supportsInsertion() {
            return mode == Mode.SINK;
        }

        /** 只有发电端能被取电 */
        @Override
        public boolean supportsExtraction() {
            return mode == Mode.SOURCE;
        }

        /** 外部请求输入时先按剩余容量截断 */
        @Override
        public long insert(long amount, TransactionContext transaction) {
            if (!supportsInsertion()) {
                return 0;
            }
            long received = reserve(Math.min(amount, CAPACITY - stored), transaction);
            stored = stored + received;
            return received;
        }

        /** 取电和发电机自动向外送电共用每刻限额 */
        @Override
        public long extract(long amount, TransactionContext transaction) {
            if (!supportsExtraction()) {
                return 0;
            }
            long delivered = reserve(Math.min(amount, stored), transaction);
            stored = stored - delivered;
            return delivered;
        }

        /** 同一刻多次访问仍受上限约束，已经拆除或卸载的设备不再响应 */
        private long reserve(long amount, TransactionContext transaction) {
            if (amount < 0) {
                throw new IllegalArgumentException("传输量不能为负数");
            }
            if (amount == 0 || owner.isRemoved() || !(owner.getLevel() instanceof ServerLevel level)) {
                return 0;
            }
            if (!SapphireSignal.loaded(level, owner.getBlockPos())) {
                return 0;
            }
            long now = level.getGameTime();
            long spent = 0;
            if (tick == now) {
                spent = used;
            }
            if (limited) {
                amount = Math.min(amount, GRID_LIMIT - spent);
            }
            if (amount > 0) {
                updateSnapshots(transaction);
                if (limited) {
                    tick = now;
                    used = spent + amount;
                }
            }
            return amount;
        }

        /** API 读取缓存不会占用传输额度 */
        @Override
        public long getAmount() {
            return stored;
        }

        /** 报告实际容量，便于其他模组显示仪表 */
        @Override
        public long getCapacity() {
            return CAPACITY;
        }
    }
}
