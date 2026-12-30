package dev.sapphirelogic.resonance.content.creature;

import dev.sapphirelogic.resonance.tools.arena.ArenaKind;
import dev.sapphirelogic.resonance.tools.combat.ChimeAttack;
import dev.sapphirelogic.resonance.tools.combat.ClockDial;
import dev.sapphirelogic.resonance.tools.combat.MeleeWindow;
import dev.sapphirelogic.resonance.tools.creature.Family;
import dev.sapphirelogic.resonance.tools.creature.ArenaGuardian;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.UUID;

/** 三声钟响依次放电、掀起地波和落锤。第四拍无声，存储单元里留下的那一击会打回胸甲 */
public final class PendulumColossus extends ArenaGuardian {
    public static final int NORMAL_BEAT = 32;
    public static final int FAST_BEAT = 24;
    private static final int ARM_LEAD = 16;
    public static final int WAKE_TICKS = ColossusEffects.INSTANCE.entranceTicks;
    public static final int STAGGER_TICKS = 24;
    public static final float SCALE = 2.9F;
    public static final float HEALTH = 200;
    public static final float RETURN_DAMAGE = 18;
    static final int RANGE = 23;
    private static final int EMPTY_TICKS = 120;
    public static final int LOCK_COUNT = 3;
    private static final int VANILLA_HURT_THRESHOLD = 10;
    private static final Family FAMILY = new Family("pendulum_colossus", 2.78F, 4.82F, 3.68F);
    private static final EntityDataAccessor<Integer> PERIOD =
            SynchedEntityData.defineId(PendulumColossus.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LOCKS =
            SynchedEntityData.defineId(PendulumColossus.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SAVED_BEAT =
            SynchedEntityData.defineId(PendulumColossus.class, EntityDataSerializers.INT);
    private final MeleeWindow melee = new MeleeWindow();
    private final ClockSquad squad = new ClockSquad();
    private final ClockDial dial = new ClockDial();
    private final ChimeAttack attack = new ChimeAttack(this);
    private int elapsed;
    private int quiet;
    private boolean wave;
    private UUID challenger;

    /** 巨像固定在钟盘中心，不受水流和击退影响 */
    public PendulumColossus(EntityType<PendulumColossus> type, Level level) {
        super(type, level, ColossusEffects.INSTANCE, ArenaKind.CLOCK);
    }

    /** 三条分界线与招兵用的血量阈值共用同一份配置 */
    @Override
    public int healthSegments() {
        return ClockSquad.SEGMENTS;
    }

    /** 每座钟庭只放置一尊，不参加日常随机刷怪 */
    public static void register() {
        FAMILY.guardian(PendulumColossus::new, HEALTH, SCALE);
    }

    /** 主手或副手的紫水晶碎片都可以敲钟，使用后仍留在手中 */
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (phase() != Phase.SLEEP || player.isSpectator()) {
            return super.mobInteract(player, hand);
        }
        var held = player.getItemInHand(hand);
        if (hand == InteractionHand.MAIN_HAND && held.isEmpty() && player.getOffhandItem().is(Items.AMETHYST_SHARD)) {
            return InteractionResult.PASS;
        }
        if (!held.is(Items.AMETHYST_SHARD)) {
            return super.mobInteract(player, hand);
        }
        if (level() instanceof ServerLevel server && server.getDifficulty() != Difficulty.PEACEFUL
                && player instanceof ServerPlayer user && binding().update(server) && binding().permits(user)) {
            wake(server, player);
        }
        return InteractionResult.SUCCESS;
    }

    /** 只免疫影响机身移动的控制，发光等其他效果仍由原版处理 */
    @Override
    public boolean addEffect(MobEffectInstance effect, Entity source) {
        if (resists(effect)) {
            return false;
        }
        return super.addEffect(effect, source);
    }

    /** 强制施加也沿用相同的控制免疫范围 */
    @Override
    public void forceAddEffect(MobEffectInstance effect, Entity source) {
        if (!resists(effect)) {
            super.forceAddEffect(effect, source);
        }
    }

    /** 细雪不会冻住铜制关节 */
    @Override
    public boolean canFreeze() {
        return false;
    }

    /** 蓝晶电路造成的停摆是机关动作，不受药水免疫影响 */
    private boolean resists(MobEffectInstance effect) {
        return effect.is(MobEffects.SLOWNESS) || effect.is(MobEffects.LEVITATION) || effect.is(MobEffects.FREEZING);
    }

    /** 战斗期间允许正常近战。先排除弹射物和间接伤害，避免把射手误判成挥剑的玩家 */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (!isAlive() || !binding().update(level)) {
            return false;
        }
        if (source.is(DamageTypeTags.IS_PROJECTILE) || source.is(DamageTypeTags.IS_EXPLOSION)) {
            return false;
        }
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurtServer(level, source, amount);
        }
        if (phase() == Phase.SLEEP || level.getDifficulty() == Difficulty.PEACEFUL) {
            return false;
        }
        if (!(source.getEntity() instanceof ServerPlayer player) || source.getDirectEntity() != player || !nearby(player)) {
            return false;
        }
        long time = level.getGameTime();
        float available = melee.remaining(time);
        if (available <= 0 || !Float.isFinite(amount) || amount <= 0) {
            return false;
        }
        // 受伤冷却期间原版只补两次攻击的差值，限制实际损失时先把它扣除的部分加回来
        float allowed = available;
        if (damageCooldownTime > VANILLA_HURT_THRESHOLD && !source.is(DamageTypeTags.BYPASSES_COOLDOWN)) {
            allowed = allowed + lastHurt;
        }
        float before = getHealth();
        boolean hit = super.hurtServer(level, source, Math.min(allowed, amount));
        melee.record(time, before - getHealth());
        return hit;
    }

    /** 服务器决定每一拍的开始和结束，途中新加入的玩家也能看见同一位置的摆锤 */
    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(PERIOD, NORMAL_BEAT);
        data.define(LOCKS, 0);
        data.define(SAVED_BEAT, 0);
    }

    /** 一小节内拍长不变，血量降到一半后从下一小节起加速 */
    public int period() {
        return entityData.get(PERIOD);
    }

    /** 已弹开的铜扣只标记反击进度，不再影响近战伤害 */
    public int brokenLocks() {
        return entityData.get(LOCKS);
    }

    /** 零表示尚未存招，一至三对应三次钟声 */
    public int savedBeat() {
        return entityData.get(SAVED_BEAT);
    }

    /** 无人时暂时挂起战斗，玩家回来后重新预警，不补算离场时的攻击 */
    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        setDeltaMovement(Vec3.ZERO);
        if (phase() == Phase.SLEEP) {
            return;
        }
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            rest(level);
            return;
        }
        List<ServerPlayer> players = level.getPlayers(this::nearby);
        showHealth(players);
        if (players.isEmpty()) {
            if (quiet == 0) {
                dial.silence(level);
            }
            quiet = quiet + 1;
            if (quiet >= EMPTY_TICKS) {
                rest(level);
            }
            return;
        }
        if (quiet > 0) {
            prepare(level);
        }
        ServerPlayer nearest = closest(players);
        face(nearest);
        dial.tick(level, elapsed + 1, phaseDuration());
        if (phase() == Phase.WAKE || phase() == Phase.STALLED) {
            ready(level, nearest);
        } else if (phase() == Phase.OPEN) {
            silentBeat(level, nearest);
        } else {
            playBeat(level, nearest, players);
        }
    }

    /** 大钟的亮灯时间和巨像的动作时长共用这一份配置 */
    private int phaseDuration() {
        if (phase() == Phase.WAKE) {
            return WAKE_TICKS;
        }
        if (phase() == Phase.STALLED) {
            return STAGGER_TICKS;
        }
        return period();
    }

    /** 唤醒和停摆结束时从第一拍重新开始，提前亮灯给玩家留出靠近按钮的时间 */
    private void ready(ServerLevel level, ServerPlayer nearest) {
        int duration = phaseDuration();
        if (phase() == Phase.WAKE) {
            opening(level, elapsed);
        }
        if (elapsed == duration - ARM_LEAD) {
            dial.start(level, nearest.blockPosition());
        }
        elapsed = elapsed + 1;
        if (elapsed >= duration) {
            firstBeat(level);
        }
    }

    /** 同一次蓄力只读一次生命值，以免半拍换速让玩家错过落锤时机 */
    private void firstBeat(ServerLevel level) {
        int duration = NORMAL_BEAT;
        if (getHealth() <= getMaxHealth() / 2) {
            duration = FAST_BEAT;
        }
        if (binding().official()) {
            squad.warn(level, this);
        }
        entityData.set(PERIOD, duration);
        entityData.set(SAVED_BEAT, 0);
        wave = false;
        change(Phase.CIRCUIT);
        dial.mark(level, 1);
    }

    /** 按钮接通后必须等存储单元真的写入才挡住攻击，一小节最多存一击 */
    private void playBeat(ServerLevel level, ServerPlayer nearest, List<ServerPlayer> players) {
        int number = beatNumber();
        if (dial.capture(level, elapsed)) {
            entityData.set(SAVED_BEAT, number);
            playSound(SoundEvents.AMETHYST_BLOCK_RESONATE, 1.1F, 1.45F);
        }
        if (wave) {
            attack.sweep(level, players, elapsed, period());
        }
        if (savedBeat() != number) {
            attack.warnPlayers(level, elapsed, phase(), dial.slope());
        }
        elapsed = elapsed + 1;
        if (elapsed < period()) {
            return;
        }
        playSound(SoundEvents.BELL_BLOCK, 1.15F, 0.65F + number * 0.2F);
        boolean blocked = savedBeat() == number;
        if (phase() == Phase.CIRCUIT) {
            if (binding().official()) {
                squad.deploy(level, this);
            }
            if (!blocked) {
                attack.discharge(level, players, dial.slope());
            }
            dial.mark(level, 2);
            change(Phase.CHARGE);
        } else if (phase() == Phase.CHARGE) {
            wave = !blocked;
            attack.prepare(nearest);
            dial.mark(level, 3);
            change(Phase.AIM);
        } else {
            if (!blocked) {
                attack.strike(level, players);
            }
            wave = false;
            change(Phase.OPEN);
            dial.hold(level);
            if (dial.read(level) == null) {
                entityData.set(SAVED_BEAT, 0);
            }
        }
    }

    /** 第四拍没有钟声。读取仍然有效的 Q 输出，再让复位线清零，防止同一击重复结算 */
    private void silentBeat(ServerLevel level, ServerPlayer nearest) {
        Vec3 lamp = dial.read(level);
        if (lamp != null) {
            attack.rebound(level, lamp, elapsed, period());
        }
        elapsed = elapsed + 1;
        if (elapsed < period()) {
            return;
        }
        dial.silence(level);
        if (lamp == null) {
            dial.start(level, nearest.blockPosition());
            firstBeat(level);
            return;
        }
        attack.interrupt(level, lamp);
        change(Phase.STALLED);
        dial.show(level, true);
        entityData.set(LOCKS, Math.min(LOCK_COUNT, brokenLocks() + 1));
        playSound(SoundEvents.ANVIL_LAND, 0.7F, 0.68F);
        counter(level, nearest);
    }

    /** 机关单独结算回击，玩家原来有几刻伤害冷却，回击后就还剩几刻 */
    private void counter(ServerLevel level, ServerPlayer player) {
        int cooldown = damageCooldownTime;
        float previous = lastHurt;
        damageCooldownTime = 0;
        try {
            super.hurtServer(level, damageSources().playerAttack(player), RETURN_DAMAGE);
        } finally {
            damageCooldownTime = cooldown;
            lastHurt = previous;
        }
    }

    /** 前三拍的动作和钟盘地灯一一对应 */
    private int beatNumber() {
        if (phase() == Phase.CIRCUIT) {
            return 1;
        }
        if (phase() == Phase.CHARGE) {
            return 2;
        }
        return 3;
    }

    /** 只把长期战果写入存档，不保留上一刻将要落下的攻击 */
    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("ClockActive", phase() != Phase.SLEEP);
        output.putInt("ClockLocks", brokenLocks());
        squad.save(output);
        if (phase() != Phase.SLEEP) {
            melee.save(output.child("ClockMelee"), level().getGameTime());
        }
        output.storeNullable("ClockChallenger", UUIDUtil.CODEC, challenger);
    }

    /** 读档后先进入唤醒动作，等场地所在区块可以读取后再接入灯路 */
    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        challenger = input.read("ClockChallenger", UUIDUtil.CODEC).orElse(null);
        melee.read(input.childOrEmpty("ClockMelee"));
        squad.read(input);
        int lost = input.getIntOr("ClockLocks", 0);
        entityData.set(LOCKS, Math.clamp(lost, 0, LOCK_COUNT));
        if (input.getBooleanOr("ClockActive", false)) {
            quiet = 1;
            change(Phase.WAKE);
        } else {
            change(Phase.SLEEP);
        }
    }

    /** 试打从沉睡开始，复制来的援兵名单不能让这只巨像指挥别人的队伍 */
    @Override
    public void beginPractice() {
        challenger = null;
        quiet = 0;
        melee.clear();
        squad.clear();
        entityData.set(LOCKS, 0);
        entityData.set(SAVED_BEAT, 0);
        change(Phase.SLEEP);
    }

    /** 击败后让四个写入台和地面的拍灯一同复位 */
    @Override
    protected void closeArena() {
        if (level() instanceof ServerLevel server) {
            dial.silence(server);
            squad.dismiss(server, this);
        }
    }

    /** 开始挑战时保留玩家为巨像起的名字 */
    private void wake(ServerLevel level, Player player) {
        challenger = player.getUUID();
        prepare(level);
        playSound(SoundEvents.BELL_BLOCK, 1.2F, 0.55F);
    }

    /** 重置拍子和场地，不恢复玩家已经打掉的铜扣 */
    private void prepare(ServerLevel level) {
        quiet = 0;
        entityData.set(SAVED_BEAT, 0);
        if (binding().official()) {
            dial.reset(level, binding().center());
        }
        binding().active(true);
        dial.show(level, false);
        change(Phase.WAKE);
    }

    /** 场中无人或切到和平难度时，恢复未触发的雕像 */
    private void rest(ServerLevel level) {
        challenger = null;
        quiet = 0;
        hideHealth();
        if (binding().official()) {
            dial.reset(level, binding().center());
        }
        entityData.set(LOCKS, 0);
        entityData.set(SAVED_BEAT, 0);
        binding().active(false);
        if (binding().official()) {
            squad.dismiss(level, this);
        }
        melee.clear();
        setHealth(getMaxHealth());
        change(Phase.SLEEP);
    }

    /** 换拍只改变动作与核心的亮灭，不会重置血条 */
    private void change(Phase phase) {
        elapsed = 0;
        showPhase(phase);
        setBright(phase == Phase.OPEN || phase == Phase.STALLED);
    }

    /** 只接受本场召来的发条兵，上一场迟加载的个体不能混进新队伍 */
    boolean commands(ClockworkSoldier soldier) {
        return binding().official() && isAlive() && phase() != Phase.SLEEP && squad.contains(soldier);
    }

    /** 发条兵不追出场地，玩家暂时离开时也停止锁定 */
    boolean fighting(ServerPlayer player) {
        return quiet == 0 && nearby(player);
    }

    /** 生存玩家可一起挑战，创造玩家只有亲手唤醒时才会参与演示 */
    private boolean nearby(ServerPlayer player) {
        if (player.isCreative() && !player.getUUID().equals(challenger)) {
            return false;
        }
        if (!player.isAlive() || player.isSpectator() || player.level() != level()) {
            return false;
        }
        return Math.abs(player.getY() - getY()) <= 5 && distanceToSqr(player) <= RANGE * RANGE
                && binding().permits(player);
    }
}
