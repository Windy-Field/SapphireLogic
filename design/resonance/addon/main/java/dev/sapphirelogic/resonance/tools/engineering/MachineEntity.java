package dev.sapphirelogic.resonance.tools.engineering;

import dev.sapphirelogic.tools.wire.SapphireSignal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** 工作单元只在区块运行时检查附近变化，设备没有任何全局常驻任务 */
public abstract class MachineEntity extends BlockEntity {
    private static final int RECHECK = 8;
    private final RotaryMotion motion = new RotaryMotion();
    private boolean dirty = true;

    /** 从机壳取得对应的方块实体类型 */
    protected MachineEntity(BlockPos pos, BlockState state) {
        super(((MachineBlock) state.getBlock()).type(), pos, state);
    }

    /** 直接邻居改变时下一刻重算，其余结构每八刻错峰复核一次 */
    protected abstract void inspect(ServerLevel level);

    /** 只有正在加工或移动的设备需要逐刻推进 */
    protected void progress(ServerLevel level) {
    }

    /** 默认点击显示状态，具体设备可接管操作 */
    public void operate(ServerLevel level, Player player) {
        if (stage() == MachineBlock.INCOMPLETE) {
            tell(player, "incomplete");
        } else if (stage() == MachineBlock.IDLE) {
            tell(player, "idle");
        } else {
            tell(player, "running");
        }
    }

    /** 每台设备独立检查自己的输入，不调用周围其他设备的更新逻辑 */
    static void tick(Level level, BlockPos pos, BlockState state, MachineEntity entity) {
        if (level instanceof ServerLevel server) {
            long slot = level.getGameTime() + pos.getX() + pos.getZ();
            if (entity.dirty || slot % RECHECK == 0) {
                entity.dirty = false;
                entity.inspect(server);
            }
            entity.progress(server);
        }
    }

    /** 排队检查，避免电路递归触发机器更新 */
    public final void invalidate() {
        dirty = true;
    }

    /** 本次只在结构完整性或方向改变时同步状态 */
    protected void drive(ServerLevel level, boolean formed, int direction) {
        int next = MachineBlock.IDLE;
        if (!formed) {
            next = MachineBlock.INCOMPLETE;
            direction = 0;
        } else if (direction > 0) {
            next = MachineBlock.FORWARD;
        } else if (direction < 0) {
            next = MachineBlock.BACKWARD;
        }
        if (next != stage()) {
            motion.turn(level.getGameTime(), direction);
            level.setBlock(worldPosition, getBlockState().setValue(MachineBlock.STAGE, next), Block.UPDATE_CLIENTS);
            sync(level);
        }
    }

    /** 读取相邻红石或蓝晶输入，只用它们控制本机 */
    protected boolean commanded(ServerLevel level) {
        for (Direction side : Direction.values()) {
            BlockPos source = worldPosition.relative(side);
            if (!SapphireSignal.loaded(level, source)) {
                continue;
            }
            if (SapphireSignal.read(level, worldPosition, side) || level.getSignal(source, side) > 0) {
                return true;
            }
        }
        return false;
    }

    /** 取本机朝向用于旋转局部结构 */
    public final Direction front() {
        return getBlockState().getValue(MachineBlock.FRONT);
    }

    /** 运行档位同时决定静态纹理 */
    public final int stage() {
        return getBlockState().getValue(MachineBlock.STAGE);
    }

    /** 客户端每帧只采样运动数据，不按帧修改服务器状态 */
    public final RotaryMotion motion() {
        return motion;
    }

    /** 在快捷栏上方显示资源包可替换的提示 */
    protected static void tell(Player player, String key) {
        player.sendOverlayMessage(Component.translatable("works.sapphirelogic_resonance." + key));
    }

    /** 只有可见状态改变时才通知附近玩家 */
    protected final void sync(ServerLevel level) {
        setChanged();
        var state = getBlockState();
        level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
    }

    /** 把当前角度曲线保存在区块数据中 */
    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        motion.write(output);
    }

    /** 读取区块后先验证周围装置，再继续工作 */
    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        motion.read(input);
        dirty = true;
    }

    /** 使用原版方块实体的同步包 */
    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** 新进入视距的玩家直接收到当前运动阶段 */
    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        return saveCustomOnly(registries);
    }
}
