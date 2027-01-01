package dev.sapphirelogic.resonance.content.creature;

import dev.sapphirelogic.resonance.tools.arena.ArenaKind;
import dev.sapphirelogic.resonance.tools.combat.ListenerVolley;
import dev.sapphirelogic.resonance.tools.combat.RescueHook;
import dev.sapphirelogic.resonance.tools.combat.StationLayout;
import dev.sapphirelogic.resonance.tools.combat.StationReceiver;
import dev.sapphirelogic.resonance.tools.combat.StationRoute;
import dev.sapphirelogic.resonance.tools.combat.StationSignal;
import dev.sapphirelogic.resonance.tools.creature.ArenaGuardian;
import dev.sapphirelogic.resonance.tools.creature.Family;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** 末班站的零号救援机，报台只负责让它打开护甲，玩家击中后才结算一轮 */
public final class Listener extends ArenaGuardian {
    public static final int ROUNDS = 18;
    public static final int CALL_TICKS = 320;
    public static final int OPENING = 10;
    public static final int OPEN_TICKS = 100;
    public static final int DODGE_TICKS = 120;
    public static final int ROUND_DAMAGE = 15;
    public static final int SOS_HEALTH = 120;
    public static final int ARMOR = ROUNDS * ROUND_DAMAGE;
    public static final int HEALTH = ARMOR + SOS_HEALTH;
    public static final int BREAK_TICKS = 36;
    public static final float SCALE = 4.5F;
    private static final int REPLY_TICKS = 90;
    private static final int APPROACH_LIMIT = 132;
    private static final double WAKE_RANGE = 9;
    private static final double RANGE = 61;
    private static final EntityDataAccessor<Long> CLOSED_AT =
            SynchedEntityData.defineId(Listener.class, EntityDataSerializers.LONG);
    private static final Family FAMILY = new Family("listener", 1.58F, 1.28F, 1.04F);
    private static final EntityDataAccessor<Integer> CALL =
            SynchedEntityData.defineId(Listener.class, EntityDataSerializers.INT);
    // 注册顺序与原有网络字段相同，实体构造之前就要分配好所有编号
    private static final ListenerHooks.Fields HOOK_FIELDS = new ListenerHooks.Fields();
    private static final ListenerShots.Fields SHOT_FIELDS = new ListenerShots.Fields();
    private static final StationSignal[] CODES = StationSignal.values();
    public final ListenerHooks hooks = new ListenerHooks(this, HOOK_FIELDS);
    public final ListenerShots shots = new ListenerShots(entityData, SHOT_FIELDS);
    private final StationReceiver radio = new StationReceiver();
    private final ListenerVolley barrage = new ListenerVolley(this);
    private final RescueHook rescueHook = new RescueHook(this);
    private final StationRoute route = new StationRoute(this);
    private StationLayout deck;
    private boolean enabled;
    private boolean allowHealth;
    private float minimumHealth;
    private boolean safe;

    /** 只有自然生成时留下的守卫能与末班站登记配对 */
    public Listener(EntityType<Listener> type, Level level) {
        super(type, level, ListenerEffects.INSTANCE, ArenaKind.STATION);
    }

    /** 只在自然生成的末班站中出现 */
    public static void register() {
        FAMILY.guardian(Listener::new, HEALTH, SCALE);
    }

    /** 普通阶段按十八段装甲显示，求救时换成一条连续的红色生命条 */
    @Override
    public int healthSegments() {
        if (getHealth() <= SOS_HEALTH) {
            return 1;
        }
        return ROUNDS;
    }

    /** 预留的生命值不会混入装甲刻度，最后一击也不会把伤害带入求救阶段 */
    @Override
    protected float healthProgress() {
        if (getHealth() <= SOS_HEALTH) {
            return getHealth() / SOS_HEALTH;
        }
        return (getHealth() - SOS_HEALTH) / ARMOR;
    }

    /** 标题始终只有原名，阶段变化靠颜色和机身表现 */
    @Override
    protected BossEvent.BossBarColor barColor() {
        if (getHealth() <= SOS_HEALTH) {
            return BossEvent.BossBarColor.RED;
        }
        return super.barColor();
    }

    /** 不足一层的伤害保留到下封随机来报，只有完整的一层才计入进度 */
    public int completedRounds() {
        float armor = Math.max(0, getHealth() - SOS_HEALTH);
        int remaining = Mth.ceil(armor / ROUND_DAMAGE);
        return Math.clamp(ROUNDS - remaining, 0, ROUNDS);
    }

    /** 所有玩家共用本层剩余伤害额度，求救阶段不经过这个限制 */
    public float remainingDamage() {
        int layersAfterHit = Math.max(0, ROUNDS - completedRounds() - 1);
        int threshold = SOS_HEALTH + layersAfterHit * ROUND_DAMAGE;
        return Math.max(0, getHealth() - threshold);
    }

    /** 每次提问都重新抽取呼号，客户端只显示服务器已选的那一封 */
    public StationSignal question() {
        return CODES[entityData.get(CALL)];
    }

    /** 动画展开到位后才能命中，截止刻不再接受迟到的伤害 */
    public boolean exposed() {
        if (phase() == Phase.DISTRESS) {
            return true;
        }
        int age = poseTicks();
        return phase() == Phase.OPEN && age >= OPENING && age < OPENING + OPEN_TICKS;
    }

    /** 锁甲伤害判定立即生效，客户端仍按这个时间把上一轮的铜甲收回 */
    public int closingTicks() {
        long elapsed = level().getGameTime() - entityData.get(CLOSED_AT);
        return Math.clamp(elapsed, 0, 100);
    }

    /** 同步视觉状态和在途弹体，不以客户端收到消息的时间计时 */
    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(CLOSED_AT, -1000L);
        data.define(CALL, StationSignal.SILENT.ordinal());
        HOOK_FIELDS.define(data);
        SHOT_FIELDS.define(data);
    }

    /** 只有场地内的活跃玩家能触发互动，生存玩家接近也会自动唤醒 */
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (player.isSpectator() || safe) {
            return InteractionResult.PASS;
        }
        ItemStack held = player.getItemInHand(hand);
        if (!(level() instanceof ServerLevel server) || !(player instanceof ServerPlayer user)) {
            return super.mobInteract(player, hand);
        }
        if (server.getDifficulty() == Difficulty.PEACEFUL || !binding().update(server) || !nearby(user)) {
            return InteractionResult.PASS;
        }
        if (phase() == Phase.SLEEP && held.is(Items.AMETHYST_SHARD)) {
            enabled = true;
            return InteractionResult.SUCCESS;
        }
        return super.mobInteract(player, hand);
    }

    /** 旁观者、其他楼层和相邻挑战区的玩家不参与这场战斗 */
    @Override
    protected boolean inRange(ServerPlayer player) {
        return Math.abs(player.getY() - getY()) <= StationLayout.TOP + 3 && distanceToSqr(player) <= RANGE * RANGE;
    }

    /** 平时只有开甲近战能破甲，求救阶段则把每一种伤害原样交给原版战斗系统 */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (!isAlive() || safe || level.getDifficulty() == Difficulty.PEACEFUL) {
            return false;
        }
        if (!(amount > 0) || !Float.isFinite(amount)) {
            return false;
        }
        if (phase() == Phase.DISTRESS) {
            if (!binding().update(level)) {
                return false;
            }
            return super.hurtServer(level, source, amount);
        }
        if (!source.is(DamageTypes.PLAYER_ATTACK) && !source.is(DamageTypes.MACE_SMASH)) {
            return false;
        }
        if (!(source.getEntity() instanceof ServerPlayer player) || source.getDirectEntity() != player) {
            return false;
        }
        if (!nearby(player) || !player.isWithinEntityInteractionRange(this, 0.5)) {
            return false;
        }
        if (!exposed()) {
            return false;
        }
        if (!binding().update(level)) {
            return false;
        }
        if (!player.hasLineOfSight(this)) {
            return false;
        }
        // 同一场的所有近战共用剩余额度，轻击不补足，重击不越过下一条分隔线
        float before = getHealth();
        float remaining = remainingDamage();
        float limit = before - remaining;
        minimumHealth = limit;
        allowHealth = true;
        try {
            super.hurtServer(level, source, Math.min(amount, remaining));
        } finally {
            allowHealth = false;
            minimumHealth = 0;
        }
        if (getHealth() >= before) {
            return false;
        }
        if (getHealth() > limit) {
            return true;
        }
        if (completedRounds() == ROUNDS) {
            distress(level);
        } else {
            entityData.set(CLOSED_AT, level.getGameTime());
            evade();
        }
        return true;
    }

    /** 锁甲时只有受限近战和读档能改血，求救时允许原版伤害和治疗自然生效 */
    @Override
    public void setHealth(float health) {
        if (barrage == null || allowHealth || level().isClientSide() || phase() == Phase.DISTRESS && !safe) {
            super.setHealth(Math.max(minimumHealth, health));
        }
    }

    /** 管理员清除只移除实体，不走击杀、掉落和成就流程 */
    @Override
    public void kill(ServerLevel level) {
        discard();
    }

    /** 破甲以前免疫药水，求救时恢复原版药水判定 */
    @Override
    public boolean isAffectedByPotions() {
        return phase() == Phase.DISTRESS && !safe;
    }

    /** 一座站只运行一台时钟，发报与爆破分别计时 */
    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        setDeltaMovement(Vec3.ZERO);
        if (deck == null) {
            deck = new StationLayout(binding().center(), binding().rotation());
        }
        if (binding().official() && binding().session().rescued()) {
            safe = true;
        }
        List<ServerPlayer> players = audience().members(level);
        if (safe) {
            returnSignal(players);
            return;
        }
        if (level.getDifficulty() == Difficulty.PEACEFUL || players.isEmpty() || !deck.ready(level)) {
            sleep();
            return;
        }
        ServerPlayer nearest = target(players);
        if (phase() == Phase.SLEEP) {
            if (!enabled && !approached(players)) {
                return;
            }
            enabled = true;
            binding().active(true);
            barrage.start(level.getGameTime());
            if (completedRounds() == ROUNDS) {
                distress(level);
            } else {
                showPhase(Phase.WAKE);
            }
        }
        audience().show(players);
        barrage.tick(level, deck, players);
        advance(level, nearest);
    }

    /** 钩爪优先选择能看见的步行玩家。只剩避险中的队友时仍然允许回电和读带 */
    private ServerPlayer target(List<ServerPlayer> players) {
        if (phase() == Phase.DODGE && poseTicks() <= RescueHook.AIM) {
            ServerPlayer visible = audience().closest(players, this::reachable);
            if (visible != null) {
                return visible;
            }
        }
        ServerPlayer nearest = audience().closest(players, deck::onFoot);
        if (nearest == null) {
            return audience().closest(players);
        }
        return nearest;
    }

    /** 被立柱挡住的玩家不会让钩爪忽略另一位暴露的玩家 */
    private boolean reachable(ServerPlayer player) {
        return deck.onFoot(player) && hasLineOfSight(player);
    }

    /** 进入站台中心的玩家可直接开战，创造玩家需要手持紫水晶主动开始 */
    private boolean approached(List<ServerPlayer> players) {
        for (ServerPlayer player : players) {
            if (!player.isCreative() && distanceToSqr(player) <= WAKE_RANGE * WAKE_RANGE) {
                return true;
            }
        }
        return false;
    }

    /** 收信前后都先检查期限，迟到的按钮和残缺波形不能延长本轮 */
    private void advance(ServerLevel level, ServerPlayer nearest) {
        int age = poseTicks();
        if (phase() != Phase.APPROACH && phase() != Phase.DODGE) {
            route.face(nearest);
        }
        switch (phase()) {
            case WAKE:
                opening(level, age);
                if (age >= ListenerEffects.INSTANCE.entranceTicks) {
                    ask(level);
                }
                break;
            case CALL:
                ListenerEffects.INSTANCE.telegraph(this, question(), age);
                if (age >= CALL_TICKS) {
                    evade();
                } else if (radio.start(level, deck)) {
                    showPhase(Phase.RECEIVE);
                }
                break;
            case RECEIVE:
                if (radio.read(level, deck)) {
                    accept(radio.received(), radio.speaker());
                }
                break;
            case APPROACH:
                walkToRadio(level, age);
                break;
            case OPEN:
                if (age >= OPENING + OPEN_TICKS) {
                    entityData.set(CLOSED_AT, level.getGameTime());
                    evade();
                }
                break;
            case DODGE:
                retreat(level, nearest, age);
                break;
            case DISTRESS:
                emergency(level, nearest, age);
                break;
            default:
                break;
        }
    }

    /** 每次重新询问独立随机选择三座报台之一，不记上次的按钮 */
    private void ask(ServerLevel level) {
        if (completedRounds() == ROUNDS) {
            distress(level);
            return;
        }
        int index = getRandom().nextInt(StationSignal.CALLS.size());
        StationSignal next = StationSignal.CALLS.get(index);
        barrage.follow(next);
        entityData.set(CALL, next.ordinal());
        radio.reset(level, deck);
        showPhase(Phase.CALL);
        ListenerEffects.INSTANCE.telegraph(this, next, 0);
    }

    /** 正确回电只启动赴约和开甲动画，生命值只在近战入口改变 */
    private void accept(StationSignal received, StationSignal speaker) {
        if (received != question()) {
            playSound(SoundEvents.COPPER_BULB_TURN_OFF, 1.0F, 0.7F);
            evade();
            return;
        }
        approach(speaker);
    }

    /** 向本轮真实发声的报台靠近，抵达后再开始计算暴露时间 */
    private void approach(StationSignal speaker) {
        route.start(deck.berth(speaker));
        showPhase(Phase.APPROACH);
        playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.1F, 1.0F);
    }

    /** 沿站台的空旷检修带移动，到达喇叭侧面再展开担架 */
    private void walkToRadio(ServerLevel level, int age) {
        if (route.advance(level, deck)) {
            expose();
        } else if (age >= APPROACH_LIMIT) {
            evade();
        }
    }

    /** 展开期间仍免疫伤害，全队在同一轮合计最多打破一片护甲 */
    private void expose() {
        showPhase(Phase.OPEN);
        playSound(SoundEvents.IRON_GOLEM_REPAIR, 1.1F, 0.8F);
    }

    /** 错报、超时和破甲都立即关上护甲，停止认领任何下一封信 */
    private void evade() {
        entityData.set(CALL, StationSignal.SILENT.ordinal());
        route.start(deck.berth(StationSignal.SILENT));
        rescueHook.reset();
        showPhase(Phase.DODGE);
    }

    /** 退到中线再发射救援钩。躲避期间不读取报台，即使两边都按也不能提前结束 */
    private void retreat(ServerLevel level, ServerPlayer nearest, int age) {
        if (age >= DODGE_TICKS) {
            rescueHook.reset();
            ask(level);
            return;
        }
        if (age < RescueHook.AIM && route.advance(level, deck)) {
            route.face(nearest);
        }
        rescueHook.tick(level, deck, nearest, age);
    }

    /** 最后一层装甲打满的同一刻继续开着核心，保留真实剩余生命，无需任何按钮 */
    private void distress(ServerLevel level) {
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(SOS_HEALTH);
        damageCooldownTime = 0;
        route.discard();
        barrage.follow(StationSignal.SOS);
        entityData.set(CALL, StationSignal.SOS.ordinal());
        radio.reset(level, deck);
        showPhase(Phase.DISTRESS);
        ListenerEffects.INSTANCE.telegraph(this, StationSignal.SOS, 0);
    }

    /** 护板脱落后边发报边追踪站台上的玩家，值班室内仍可以安静操作读带机 */
    private void emergency(ServerLevel level, ServerPlayer player, int age) {
        ListenerEffects.INSTANCE.overload(level, this, age);
        if (radio.rescue(level, deck)) {
            acknowledge(level);
            return;
        }
        if (age >= BREAK_TICKS) {
            route.pursue(level, deck, player, age);
        }
    }

    /** 先把救回状态写进原有场地，再给仍在场的玩家记录进度 */
    private void acknowledge(ServerLevel level) {
        if (binding().official()) {
            if (!binding().rescue()) {
                return;
            }
            ItemStack tag = new ItemStack(Items.NAME_TAG);
            tag.set(DataComponents.CUSTOM_NAME, Component.translatable("listener.sapphirelogic.rescued_tag"));
            spawnAtLocation(level, tag);
        }
        safe = true;
        closeArena();
        entityData.set(CALL, StationSignal.R.ordinal());
        showPhase(Phase.REPLY);
        ListenerEffects.INSTANCE.telegraph(this, StationSignal.R, 0);
    }

    /** 零号只回一次短长短，之后留在站台上，不重复领取奖励 */
    private void returnSignal(List<ServerPlayer> players) {
        if (phase() == Phase.REPLY) {
            ListenerEffects.INSTANCE.telegraph(this, StationSignal.R, poseTicks());
            if (poseTicks() < REPLY_TICKS) {
                return;
            }
        }
        if (phase() != Phase.RESCUED) {
            showPhase(Phase.RESCUED);
        }
        if (!players.isEmpty()) {
            route.face(audience().closest(players));
        }
    }

    /** 失去场内目标时清掉在途弹体和临时应答，保留已破的装甲 */
    private void sleep() {
        if (phase() != Phase.SLEEP) {
            closeArena();
            binding().active(false);
            entityData.set(CALL, StationSignal.SILENT.ordinal());
            showPhase(Phase.SLEEP);
        }
    }

    /** 场外个体没有练习资格 */
    @Override
    public void beginPractice() {
        suspendGuardian();
    }

    /** 关闭首领条与所有未落地的爆破弹 */
    @Override
    protected void closeArena() {
        barrage.clear();
        route.discard();
        audience().hide();
        rescueHook.reset();
    }

    /** 只保存持续状态，重载后重新出题和预警 */
    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("ListenerAwake", enabled);
        output.putBoolean("ListenerRescued", safe);
    }

    /** 读回完整生命和接回记录，绝不沿用离线前的伤害窗口 */
    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        allowHealth = true;
        try {
            super.readAdditionalSaveData(input);
        } finally {
            allowHealth = false;
        }
        enabled = input.getBooleanOr("ListenerAwake", false);
        safe = input.getBooleanOr("ListenerRescued", false);
    }
}
