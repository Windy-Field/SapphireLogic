package dev.sapphirelogic.resonance.tools.combat;

import dev.sapphirelogic.resonance.content.creature.Listener;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** 每个目标分到一枚追踪弹和一枚预判弹。所有弹同刻起飞、同刻爆炸，每人只扣一次血 */
public final class ListenerVolley {
    public static final int MIN_INTERVAL = 120;
    public static final int MAX_INTERVAL = 160;
    public static final int FLIGHT = 30;
    public static final int GUIDED_COUNT = 2;
    public static final int TRACK_TICKS = trackingTicks(FLIGHT);
    public static final int EARLY_MIN = 2;
    public static final int EARLY_MAX = 3;
    public static final int LATE_MIN = 3;
    public static final int LATE_MAX = 5;
    public static final int MAX_GUIDED = GUIDED_COUNT * TargetRotation.LIMIT;
    public static final int MAX_COUNT = LATE_MAX - GUIDED_COUNT + MAX_GUIDED;
    public static final int FIRST_DAMAGE = 8;
    public static final int FINAL_DAMAGE = 12;
    public static final double REACH = 3;
    public static final double CORNER = 2;
    public static final double MUZZLE_HEIGHT = 22 * Listener.SCALE / 16;
    private static final double ARC_HEIGHT = 6;
    private static final DustParticleOptions RED = new DustParticleOptions(0xFF1622, 2.25F);
    private static final DustParticleOptions GOLD = new DustParticleOptions(0xFFAA31, 1.55F);

    private final Listener source;
    private final TargetRotation rotation = new TargetRotation();
    private final StationSalvo salvo = new StationSalvo();
    private long nextLaunch;
    private long launched;
    private int damage;
    private StationSignal order = StationSignal.SILENT;
    private int symbol;

    /** 只在一次战斗期间保留倒计时，不保存玩家对象 */
    public ListenerVolley(Listener source) {
        this.source = source;
    }

    /** 新战斗和读档恢复都先给足反应时间，不补发玩家离开期间的攻击 */
    public void start(long now) {
        clear();
        nextLaunch = now + interval();
    }

    /** 移除所有在途判定和客户端的警戒圈 */
    public void clear() {
        nextLaunch = 0;
        rotation.clear();
        order = StationSignal.SILENT;
        symbol = 0;
        if (!salvo.marks().isEmpty()) {
            clearFlight();
        }
    }

    /** 新的普通来报从首个点划开始，切入求救时另起一组攻击顺序 */
    public void follow(StationSignal signal) {
        symbol = 0;
        order = signal;
    }

    /** 问询、开甲和躲避共用一个时钟，玩家对话或攻击无法加速或推迟下一组 */
    public void tick(ServerLevel level, StationLayout deck, List<ServerPlayer> players) {
        long now = level.getGameTime();
        if (nextLaunch == 0) {
            start(now);
        }
        if (!salvo.marks().isEmpty()) {
            long age = now - launched;
            if (age >= FLIGHT) {
                impact(level, deck, players);
                clearFlight();
            } else if (salvo.steer(level, deck, players, age)) {
                source.shots.guide(salvo.marks(), salvo.tracking());
            }
        }
        if (now >= nextLaunch) {
            launch(level, deck, players, now);
        }
    }

    /** 最后整整一秒留给玩家躲避，短于或等于一秒的导弹从起飞时就锁定 */
    public static int trackingTicks(int duration) {
        return Math.max(0, duration - SharedConstants.TICKS_PER_SECOND);
    }

    /** 首点固定在发射时的机身位置，末点使用服务器标出的爆心 */
    public static Vec3 flight(Vec3 start, BlockPos destination, double progress) {
        return flight(start, center(destination), progress);
    }

    /** 客户端可以在相邻瞄准点之间平滑转弯，整条弧线始终沿用原来的飞行时钟 */
    public static Vec3 flight(Vec3 start, Vec3 end, double progress) {
        double time = Math.clamp(progress, 0, 1);
        double rise = 4 * ARC_HEIGHT * time * (1 - time);
        return start.lerp(end, time).add(0, rise, 0);
    }

    /** 标线略高于粉线和按钮，爆心、预警和落地时的粒子共用坐标 */
    public static Vec3 center(BlockPos pos) {
        return Vec3.atBottomCenterOf(pos).add(0, 0.26, 0);
    }

    /** 正方形的四角各去掉一格，伤害与屏幕提示使用同一组台阶边界 */
    public static boolean inside(Vec3 feet, Vec3 impact) {
        double across = Math.abs(feet.x - impact.x);
        double along = Math.abs(feet.z - impact.z);
        if (across > REACH || along > REACH || Math.abs(feet.y - impact.y) > REACH) {
            return false;
        }
        return across <= CORNER || along <= CORNER;
    }

    /** 每次独立抽取六到八秒，起飞和落地两种间隔保持一致 */
    private int interval() {
        return source.getRandom().nextIntBetweenInclusive(MIN_INTERVAL, MAX_INTERVAL);
    }

    /** 先抽单人的弹数与威力，再按仍站在场地上的玩家分配追踪弹 */
    private void launch(ServerLevel level, StationLayout deck, List<ServerPlayer> players, long now) {
        boolean late = source.completedRounds() >= Listener.ROUNDS / 2;
        RandomSource random = source.getRandom();
        int count = random.nextIntBetweenInclusive(EARLY_MIN, EARLY_MAX);
        damage = FIRST_DAMAGE;
        if (late) {
            count = random.nextIntBetweenInclusive(LATE_MIN, LATE_MAX);
            damage = FINAL_DAMAGE;
        }
        Vec3 muzzle = source.position().add(0, MUZZLE_HEIGHT, 0);
        var selected = rotation.select(players, deck::onFoot);
        boolean dash = order.dashAt(symbol);
        salvo.launch(level, deck, selected, count, dash, random);
        nextLaunch = now + interval();
        if (salvo.marks().isEmpty()) {
            return;
        }
        launched = now;
        source.shots.launch(muzzle, salvo.marks(), launched, damage, dash, salvo.tracking());
        symbol = symbol + 1;
        level.playSound(null, muzzle.x, muzzle.y, muzzle.z, SoundEvents.TRIDENT_THROW.value(),
                SoundSource.HOSTILE, 1.6F, 0.74F);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, muzzle.x, muzzle.y, muzzle.z, 14, 0.3, 0.18, 0.3, 0.12);
        if (order == StationSignal.SOS) {
            level.sendParticles(RED, muzzle.x, muzzle.y, muzzle.z, 26, 0.6, 0.36, 0.6, 0.12);
            source.playSound(SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), 1.3F, 0.74F);
        }
    }

    /** 清掉整组预判和客户端标记，下一波重新按在场人数选人 */
    private void clearFlight() {
        salvo.clear();
        source.shots.clear();
    }

    /** 仅向场内玩家施加一次爆炸类型的伤害。声光走独立接口，不创建会改动世界的爆炸 */
    private void impact(ServerLevel level, StationLayout deck, List<ServerPlayer> players) {
        List<BlockPos> marks = salvo.marks();
        if (order == StationSignal.SOS) {
            Vec3 point = center(marks.getFirst());
            level.playSound(null, point.x, point.y, point.z, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST,
                    SoundSource.HOSTILE, 1.15F, 0.59F);
        }
        for (BlockPos mark : marks) {
            Vec3 point = center(mark);
            if (order == StationSignal.SOS) {
                plume(level, point);
            }
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, point.x, point.y, point.z, 1, 0, 0, 0, 0);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, point.x, point.y, point.z, 22, 0.8, 0.45, 0.8, 0.19);
            level.playSound(null, point.x, point.y, point.z, SoundEvents.GENERIC_EXPLODE.value(),
                    SoundSource.HOSTILE, 0.65F, 0.94F);
        }
        for (ServerPlayer player : players) {
            if (!player.isAlive() || player.isCreative() || player.isSpectator()) {
                continue;
            }
            if (!deck.onFoot(player)) {
                continue;
            }
            for (BlockPos mark : marks) {
                if (exposed(level, player, mark)) {
                    player.hurtServer(level, source.damageSources().explosion(source, source), damage);
                    break;
                }
            }
        }
    }

    /** 求救阶段的爆破扬起红色碎屑、滚烟和金色火星，只有声光效果，没有点火或方块更新 */
    private void plume(ServerLevel level, Vec3 point) {
        level.sendParticles(RED, point.x, point.y + 0.75, point.z, 36, 1.32, 0.6, 1.32, 0.14);
        level.sendParticles(GOLD, point.x, point.y + 1.75, point.z, 24, 0.61, 1.25, 0.61, 0.09);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, point.x, point.y + 1.4, point.z, 12, 0.6, 0.7, 0.6, 0.16);
        level.sendParticles(ParticleTypes.EXPLOSION, point.x, point.y + 2.6, point.z, 3, 0.35, 0.6, 0.35, 0.04);
    }

    /** 从爆心到身体检查实际墙体，跳到别的楼层或躲在整根立柱后都不会被穿墙命中 */
    private boolean exposed(ServerLevel level, ServerPlayer player, BlockPos mark) {
        Vec3 impact = center(mark);
        Vec3 feet = player.position();
        if (!inside(feet, impact)) {
            return false;
        }
        Vec3 target = feet.add(0, 0.9, 0);
        var sight = new ClipContext(impact.add(0, 0.28, 0), target, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, source);
        return level.clip(sight).getType() == HitResult.Type.MISS;
    }
}
