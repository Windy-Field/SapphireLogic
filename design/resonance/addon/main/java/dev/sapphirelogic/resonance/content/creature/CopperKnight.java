package dev.sapphirelogic.resonance.content.creature;

import dev.sapphirelogic.resonance.tools.combat.KnightDetour;
import dev.sapphirelogic.resonance.tools.combat.SafeStep;
import dev.sapphirelogic.resonance.tools.combat.ShieldAttack;
import dev.sapphirelogic.resonance.tools.arena.ArenaKind;
import dev.sapphirelogic.resonance.tools.creature.ArenaGuardian;
import dev.sapphirelogic.resonance.tools.creature.Family;
import dev.sapphirelogic.resonance.tools.worldgen.ForgeArea;
import dev.sapphirelogic.resonance.tools.worldgen.ForgePanels;
import dev.sapphirelogic.tools.wire.SapphireSignal;
import dev.sapphirelogic.tools.wire.SapphireWireBlock;
import dev.sapphirelogic.tools.wire.WireCover;
import dev.sapphirelogic.tools.wire.WireShock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** 锻场的铜甲骑士只会被带电裸线伤到，玩家可以把它的冲锋引向三条独立的地线 */
public final class CopperKnight extends ArenaGuardian implements WireShock.Footprint {
    public static final float SCALE = 1.68F;
    private static final Family FAMILY = new Family("copper_knight", 1.67F, 3.8F, 2.9F);
    private static final int HEALTH = 180;
    private static final int SHOCK_FACTOR = 3;
    private static final int SHOCKS_PER_SEGMENT = 2;
    private static final float SHOCK_DAMAGE = WireShock.BASE_DAMAGE * SHOCK_FACTOR;
    private static final int FEED_ROW = 3;
    private static final int RANGE = 29;
    private static final double LIMIT = 18.75;
    public static final int WARNING = 19;
    private static final int RECOVERY = 24;
    public static final int LIFT_SHIELD = 15;
    private static final int RUSH_LIMIT = 72;
    private final ShieldAttack attack = new ShieldAttack(this);
    private final SafeStep escape = new SafeStep(this);
    private final KnightDetour detour = new KnightDetour(this);
    private boolean stoppedShort;
    private BlockPos origin;
    private int elapsed;
    private int glowUntil;
    private int nextArmorSound;
    private boolean awake;
    private boolean connected;

    /** 骑士的出生位置就是锻场中心 */
    public CopperKnight(EntityType<CopperKnight> type, Level level) {
        super(type, level, KnightEffects.INSTANCE, ArenaKind.FORGE);
    }

    /** 以两次电击为一段，单次电击仍能看出半段变化 */
    @Override
    public int healthSegments() {
        float perSegment = SHOCK_DAMAGE * SHOCKS_PER_SEGMENT;
        return Math.max(1, Math.round(getMaxHealth() / perSegment));
    }

    /** 铜甲外观由模型提供，伤害倍率只计算一次 */
    public static void register() {
        FAMILY.guardian(CopperKnight::new, HEALTH, SCALE);
    }

    /** 落盾前线圈仍有余光，盾牌触地后只留下铜甲本来的颜色 */
    @Override
    public boolean isBright() {
        if (phase() == Phase.DEFEAT) {
            return deathTime < KnightEffects.DROP;
        }
        return super.isBright();
    }

    /** 骑士的双脚能跨在两格上。一脚踩在盖板上时，另一脚仍能落到相邻裸线上 */
    @Override
    public AABB wireFootprint() {
        AABB body = getBoundingBox();
        double rise = getY() - blockPosition().getY();
        if (onGround() && Math.abs(rise - WireCover.HEIGHT) < 0.001) {
            return body.expandTowards(0, -rise, 0);
        }
        return body;
    }

    /** 普通攻击只会碰响铜甲，管理员的清除命令仍能正常移除实体 */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (!isAlive() || !binding().update(level)) {
            return false;
        }
        if (source.is(DamageTypes.GENERIC_KILL)) {
            return super.hurtServer(level, source, amount);
        }
        if (!WireShock.electrical(source)) {
            if (source.getEntity() instanceof Player && tickCount >= nextArmorSound) {
                playSound(SoundEvents.COPPER_BULB_TURN_OFF, 0.75F, 0.6F);
                nextArmorSound = tickCount + 40;
            }
            return false;
        }
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            return false;
        }
        boolean hit = super.hurtServer(level, source, SHOCK_DAMAGE);
        if (hit && isAlive()) {
            awake = true;
            escape.shocked();
            glowUntil = tickCount + 14;
            setBright(true);
            playSound(SoundEvents.COPPER_BULB_TURN_ON, 0.7F, 1.4F);
        }
        return hit;
    }

    /** 只有开启锻场线路或实际触电后才开始挑战，断电不抹去已有的战斗进度 */
    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (binding().official()) {
            origin = binding().center();
            if (!connected && tickCount % 5 == 0) {
                var panels = ForgePanels.find(level, origin);
                connected = panels != null && panels.restore(binding().session());
            }
        } else if (origin == null) {
            origin = blockPosition().immutable();
        }
        if (isBright() && tickCount >= glowUntil) {
            setBright(false);
        }
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            awake = false;
            stopFight();
            return;
        }
        if (!awake) {
            // 骑士只对脚下线路的实际电平作出反应，机柜按键本身不能直接唤醒它
            if (!binding().official() || !connected || tickCount % 5 != 0 || !powered(level)) {
                return;
            }
            awake = true;
        }
        List<ServerPlayer> players = audience().members(level);
        audience().show(players);
        if (!players.isEmpty() && phase() == Phase.SLEEP) {
            binding().active(true);
            change(Phase.WAKE);
        }
        if (!players.isEmpty() && phase() == Phase.WAKE) {
            ServerPlayer target = audience().closest(players);
            face(target);
            opening(level, elapsed);
            elapsed = elapsed + 1;
            if (elapsed >= KnightEffects.INSTANCE.entranceTicks) {
                lock(target);
            }
            return;
        }
        // 冲锋沿已预告的路线完成，停稳后再检查脚下，避免半路突然转向
        if (phase() != Phase.RUSH && evade(level)) {
            return;
        }
        if (players.isEmpty()) {
            stopFight();
            return;
        }
        ServerPlayer target = audience().closest(players);
        elapsed = elapsed + 1;
        if (phase() == Phase.TARGET) {
            prepareRush(level);
        } else if (phase() == Phase.RUSH) {
            if (attack.rush(level, players) || elapsed >= RUSH_LIMIT) {
                stoppedShort = attack.stoppedShort();
                setDeltaMovement(Vec3.ZERO);
                change(Phase.RECOVER);
            }
        } else if (phase() == Phase.RECOVER) {
            face(target);
            if (elapsed >= RECOVERY) {
                change(Phase.SLAM);
            }
        } else if (phase() == Phase.SIDESTEP) {
            face(target);
            if (!detour.walk(elapsed)) {
                lock(target);
            }
        } else if (elapsed >= LIFT_SHIELD) {
            attack.slam(level, players);
            // 旧的冲锋已经结束，先走出柱角，再重新给玩家完整的橙线预警
            if (stoppedShort && detour.plan(level, origin, LIMIT, destination(target))) {
                change(Phase.SIDESTEP);
            } else {
                lock(target);
            }
        } else if (elapsed % 3 == 0) {
            attack.warnSlam(level);
        }
    }

    /** 即使所有玩家都退到远处，骑士也会主动离开已经通电的粉线 */
    private boolean evade(ServerLevel level) {
        if (phase() != Phase.EVADE && escape.needed(level, origin, LIMIT)) {
            change(Phase.EVADE);
        }
        if (phase() != Phase.EVADE) {
            return false;
        }
        elapsed = elapsed + 1;
        if (elapsed > 15 || escape.finished(level)) {
            setDeltaMovement(Vec3.ZERO);
            change(Phase.RECOVER);
        }
        return true;
    }

    /** 使用出生锚点限制冲锋终点，旋转后的三条线仍在同一范围内 */
    private Vec3 destination(ServerPlayer player) {
        Vec3 center = Vec3.atBottomCenterOf(origin);
        double x = Math.clamp(player.getX() - center.x, -LIMIT, LIMIT);
        double z = Math.clamp(player.getZ() - center.z, -LIMIT, LIMIT);
        return center.add(x, 0, z);
    }

    /** 侧移期间可以重新选人，开始蓄力后落点不再跟着玩家改变 */
    private void lock(ServerPlayer player) {
        stoppedShort = false;
        attack.aim(destination(player));
        face(player);
        change(Phase.TARGET);
        playSound(SoundEvents.IRON_GOLEM_ATTACK, 0.8F, 0.7F);
    }

    /** 半血后缩短举盾前的准备时间，脚下的线路仍沿用普通触电间隔 */
    private void prepareRush(ServerLevel level) {
        int duration = WARNING;
        if (getHealth() <= getMaxHealth() / 2) {
            duration = 13;
        }
        if (elapsed >= duration) {
            change(Phase.RUSH);
        } else if (elapsed % 3 == 0) {
            attack.preview(level);
        }
    }

    /** 同步动作边界，客户端负责挥盾与摆腿 */
    private void change(Phase phase) {
        elapsed = 0;
        showPhase(phase);
    }

    /** 离场时收起血条，重进场时重新标出冲锋方向 */
    private void stopFight() {
        if (phase() != Phase.SLEEP) {
            binding().active(false);
            audience().hide();
            setDeltaMovement(Vec3.ZERO);
            change(Phase.SLEEP);
        }
    }

    /** 边柜点亮脚下的近中线，中柜点亮三格外的横线。旧锻场仍然检查两条边路 */
    private boolean powered(ServerLevel level) {
        if (active(level, origin)) {
            return true;
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (active(level, origin.relative(side, FEED_ROW))) {
                return true;
            }
            if (active(level, origin.relative(side, ForgeArea.TRACK_GAP))) {
                return true;
            }
        }
        return false;
    }

    /** 盖板隔绝接触，盖住的线仍能传递唤醒信号 */
    private boolean active(ServerLevel level, BlockPos pos) {
        if (!SapphireSignal.loaded(level, pos)) {
            return false;
        }
        var wire = level.getBlockState(pos);
        return wire.getBlock() instanceof SapphireWireBlock && wire.getValue(SapphireWireBlock.POWERED);
    }

    /** 旁观者和楼层外的玩家不参与本场战斗 */
    @Override
    protected boolean inRange(ServerPlayer player) {
        if (origin == null) {
            return false;
        }
        if (Math.abs(player.getY() - origin.getY()) > 5) {
            return false;
        }
        return player.position().distanceToSqr(Vec3.atCenterOf(origin)) <= RANGE * RANGE;
    }

    /** 关闭当前战斗，不给场外练习个体接触正式机柜的机会 */
    @Override
    protected void closeArena() {
        if (level() instanceof ServerLevel server) {
            var session = binding().session();
            var panels = ForgePanels.find(server, binding().center());
            if (panels != null) {
                panels.restore(session);
            }
        }
        awake = false;
        setDeltaMovement(Vec3.ZERO);
    }

    /** 新放置的骑士以脚下为活动中心，必须实际触电才会醒来 */
    @Override
    public void beginPractice() {
        origin = blockPosition().immutable();
        awake = false;
        change(Phase.SLEEP);
    }

    /** 保存锻场原点与唤醒状态，生命由原版保存 */
    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.storeNullable("ForgeCenter", BlockPos.CODEC, origin);
        output.putBoolean("ForgeActive", awake);
    }

    /** 读档后重新锁定目标，不能直接从半途撞上玩家 */
    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        origin = input.read("ForgeCenter", BlockPos.CODEC).orElse(null);
        awake = input.getBooleanOr("ForgeActive", false);
        setDeltaMovement(Vec3.ZERO);
        change(Phase.SLEEP);
    }
}
