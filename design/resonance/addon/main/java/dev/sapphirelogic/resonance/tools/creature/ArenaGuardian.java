package dev.sapphirelogic.resonance.tools.creature;

import dev.sapphirelogic.resonance.tools.arena.ArenaBinding;
import dev.sapphirelogic.resonance.tools.arena.ArenaKind;
import dev.sapphirelogic.resonance.tools.arena.ArenaRegistry;
import dev.sapphirelogic.resonance.tools.combat.Clockwork;
import dev.sapphirelogic.resonance.tools.combat.GuardianEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.PositionMoveRotation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.Vec3;

/** 遗迹守卫共用的场地边界、碰撞限制、血条和退场动作 */
public abstract class ArenaGuardian extends ValeAnimal implements Clockwork {
    private static final EntityDataAccessor<Integer> ACTION =
            SynchedEntityData.defineId(ArenaGuardian.class, EntityDataSerializers.INT);
    private static final Phase[] PHASES = Phase.values();
    private static final EntityDataAccessor<Long> START =
            SynchedEntityData.defineId(ArenaGuardian.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<BlockPos> LOW =
            SynchedEntityData.defineId(ArenaGuardian.class, EntityDataSerializers.BLOCK_POS);
    private static final EntityDataAccessor<BlockPos> HIGH =
            SynchedEntityData.defineId(ArenaGuardian.class, EntityDataSerializers.BLOCK_POS);
    private final GuardianEffects effects;
    private final ArenaBinding binding;
    private boolean reward;
    private final ArenaAudience audience = new ArenaAudience(this);

    /** 按最终体型确定碰撞箱，只给参与本场挑战的玩家显示血条 */
    protected ArenaGuardian(EntityType<? extends ArenaGuardian> type, Level level, GuardianEffects effects,
                            ArenaKind kind) {
        super(type, level);
        this.effects = effects;
        binding = new ArenaBinding(this, kind);
        setNoGravity(true);
        setPersistenceRequired();
        // 实体基类创建包围盒时属性还没装齐，按现在的体型补算一次
        refreshDimensions();
    }

    /** 场地身份由服务器登记，客户端仍只读取动作和血量 */
    public final ArenaBinding binding() {
        return binding;
    }

    /** 模板第一次在地形中生成时，由生成区块记下这只守卫的真实编号 */
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        EntitySpawnReason reason, SpawnGroupData group) {
        var result = super.finalizeSpawn(level, difficulty, reason, group);
        ArenaRegistry.stamp(level, reason, this);
        return result;
    }

    /** 先确认名额再执行寻路和攻击，读档次序不决定谁能控制场地 */
    @Override
    public void tick() {
        if (level() instanceof ServerLevel server && isAlive() && !binding.update(server)) {
            return;
        }
        super.tick();
    }

    /** 不删除来源冲突的旧个体，暂停时也不能挡住正常的近战操作 */
    public final void suspendGuardian() {
        audience.hide();
        setInvisible(true);
        noPhysics = true;
        setDeltaMovement(Vec3.ZERO);
    }

    /** 管理员确认旧档身份后再恢复显示 */
    public final void resumeGuardian() {
        setInvisible(false);
        noPhysics = false;
    }

    /** 隔离的个体仍能按编号找到，但不再拦截玩家准星 */
    @Override
    public boolean isPickable() {
        return !isInvisible() && super.isPickable();
    }

    /** 守卫不走传送门。场外练习和场内机关都不能被同一实体带到另一个维度 */
    @Override
    public boolean canTeleport(Level from, Level to) {
        return from == to && super.canTeleport(from, to);
    }

    /** 指令可以直接发起传送，先按原版算法把相对坐标换成最终落点 */
    @Override
    public Entity teleport(TeleportTransition transition) {
        if (transition.newLevel() != level()) {
            return null;
        }
        var from = PositionMoveRotation.of(this);
        var to = PositionMoveRotation.of(transition);
        var target = PositionMoveRotation.calculateAbsolute(from, to, transition.relatives());
        if (!binding.allowsMove(transition.newLevel(), target.position())) {
            return null;
        }
        return super.teleport(transition);
    }

    /** 默认使用原版连续血条，需要刻度的守卫按各自的战斗规则提供段数 */
    public int healthSegments() {
        return 1;
    }

    /** 只向客户端同步动作变化，骨骼运动不用每刻传送 */
    protected void showPhase(Phase phase) {
        entityData.set(START, level().getGameTime());
        entityData.set(ACTION, phase.ordinal());
    }

    /** 守卫出现在遗迹中时保持休眠 */
    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(ACTION, Phase.SLEEP.ordinal());
        data.define(START, 0L);
        data.define(LOW, BlockPos.ZERO);
        data.define(HIGH, BlockPos.ZERO);
    }

    /** 确认原生身份后只同步一次实际边界，场外试打、未认领和存疑的守卫都没有入口提示 */
    public final void setArenaBounds(BoundingBox box) {
        entityData.set(LOW, new BlockPos(box.minX(), box.minY(), box.minZ()));
        entityData.set(HIGH, new BlockPos(box.maxX(), box.maxY(), box.maxZ()));
    }

    /** 客户端依据同一份场地范围和动作决定是否显示开战方式 */
    public final boolean awaiting(Player viewer) {
        if (phase() != Phase.SLEEP || !isAlive() || isInvisible() || viewer.level() != level()) {
            return false;
        }
        if (viewer.isSpectator() || !viewer.isAlive()) {
            return false;
        }
        BlockPos low = entityData.get(LOW);
        BlockPos high = entityData.get(HIGH);
        if (low.equals(high)) {
            return false;
        }
        BlockPos pos = viewer.blockPosition();
        return pos.getX() >= low.getX() && pos.getX() <= high.getX()
                && pos.getY() >= low.getY() && pos.getY() <= high.getY()
                && pos.getZ() >= low.getZ() && pos.getZ() <= high.getZ();
    }

    /** 返回当前动作 */
    @Override
    public Phase phase() {
        return PHASES[entityData.get(ACTION)];
    }

    /** 中途进场也从当前进度播放，画面和服务器结算共用一个起拍时间 */
    @Override
    public int poseTicks() {
        if (phase() == Phase.DEFEAT) {
            return deathTime;
        }
        long ticks = level().getGameTime() - entityData.get(START);
        return Math.clamp(ticks, 0, Integer.MAX_VALUE);
    }

    /** 由各自的出场动作决定声音和火花出现的时刻 */
    protected void opening(ServerLevel level, int tick) {
        effects.entrance(level, this, tick);
    }

    /** 避免普通生物碰撞把守卫挤离场地 */
    @Override
    public boolean isPushable() {
        return false;
    }

    /** 不允许用拴绳把守卫拖出场地 */
    @Override
    public boolean canBeLeashed() {
        return false;
    }

    /** 避免矿车和船把守卫带离机关 */
    @Override
    protected boolean canRide(Entity vehicle) {
        return false;
    }

    /** 活塞不能将守卫移出场地 */
    @Override
    public PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE_ENTITY;
    }

    /** 不被水流带离机关 */
    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    /** 离开世界或被击败时及时清理客户端血条 */
    @Override
    public void onRemoval(Entity.RemovalReason reason) {
        audience.hide();
        if (reason.shouldDestroy() && binding.official()) {
            binding.finish(false);
            closeArena();
        }
        super.onRemoval(reason);
    }

    /** 玩家换维度或断线后不再保留上一场的血条 */
    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        audience.leave(player);
        super.stopSeenByPlayer(player);
    }

    /** 只调用一次原版死亡结算。清空血条后停止冲锋，不在倒下时继续伤害玩家 */
    @Override
    public void die(DamageSource source) {
        if (dead) {
            return;
        }
        if (binding.official()) {
            reward = binding.finish(!source.is(DamageTypes.GENERIC_KILL));
            closeArena();
        }
        super.die(source);
        if (dead) {
            setDeltaMovement(Vec3.ZERO);
            audience.defeated();
            showPhase(Phase.DEFEAT);
        }
    }

    /** 只有本场登记守卫第一次被正常击败时，才允许生成专属物品和经验 */
    @Override
    protected boolean shouldDropLoot(ServerLevel level) {
        return reward && super.shouldDropLoot(level);
    }

    /** 手动生成或管理员清除的守卫不能提供经验 */
    @Override
    public boolean shouldDropExperience() {
        return reward && super.shouldDropExperience();
    }

    /** 刷怪蛋或指令带来的旧进度只属于原来的守卫 */
    public abstract void beginPractice();

    /** 选敌、血条与结算共用这一台守卫的名单 */
    public final ArenaAudience audience() {
        return audience;
    }

    /** 先检查连接和维度，再使用各场地自己的楼层、范围与登记规则 */
    public final boolean nearby(ServerPlayer player) {
        if (player.level() != level() || !player.isAlive() || player.isRemoved() || player.hasDisconnected()) {
            return false;
        }
        return !player.isSpectator() && inRange(player) && binding.permits(player);
    }

    /** 具体守卫各自定义活动半径和允许参战的楼层 */
    protected abstract boolean inRange(ServerPlayer player);

    /** 只有正式守卫可在战斗结束时复位自己的机关 */
    protected abstract void closeArena();

    /** 保存归属线索，登记表独立于实体存档 */
    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        binding.save(output);
    }

    /** 等实体正式加入区块后再核对结构，反序列化阶段不查询邻区 */
    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        binding.read(input);
    }

    /** 播完独立的退场动作后再由原版移除实体，战利品不会随动画重复生成 */
    @Override
    protected void tickDeath() {
        if (deathTime + 1 >= effects.defeatTicks) {
            super.tickDeath();
            return;
        }
        deathTime = deathTime + 1;
        if (level() instanceof ServerLevel server) {
            effects.defeat(server, this, deathTime);
            if (deathTime == 6) {
                audience.hide();
            }
        }
    }

    /** 转向最近的玩家，已落在地面的标记仍保持原位 */
    protected void face(ServerPlayer player) {
        double x = player.getX() - getX();
        double z = player.getZ() - getZ();
        float yaw = (float) Math.toDegrees(Math.atan2(-x, z));
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
    }

    /** 默认血条显示完整生命比例，分阶段的守卫可以单独换算当前阶段 */
    protected float healthProgress() {
        return getHealth() / getMaxHealth();
    }

    /** 现有守卫沿用紫色，特殊阶段可以改变颜色而不改名字 */
    protected BossEvent.BossBarColor barColor() {
        return BossEvent.BossBarColor.PURPLE;
    }

}
