package dev.sapphirelogic.resonance.tools.combat;

import dev.sapphirelogic.resonance.content.creature.Listener;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

/** 两只钩爪同时发射，一只抓原位，另一只拦前路。只有真正命中的钢缆才会继续牵住玩家 */
public final class RescueHook {
    public static final int LEFT = -1;
    public static final int RIGHT = 1;
    public static final int AIM = 60;
    public static final int FLIGHT = 22;
    public static final int STRIKE = AIM + FLIGHT;
    public static final int REEL_TICKS = 12;
    public static final int PULSE_TICKS = 10;
    public static final int HOLD_TICKS = 2 * PULSE_TICKS;
    public static final int WINDUP = 8;
    private static final double TOLERANCE = 1.55;
    private static final double SIDE_STEP = 3.25;
    private static final double BREAK_DISTANCE = 2.5;
    private static final double FORCE = 0.75;
    private static final double LIFT = 0.22;
    private static final float DAMAGE = 6;
    private static final float PULSE_DAMAGE = 2;

    private final Listener source;
    private TargetMotion motion;
    private StationTarget target;
    private Vec3 left;
    private Vec3 right;
    private Vec3 caughtAt;
    private Vec3 lastContact;

    /** 每台报务员独立记录自己的目标和绞盘 */
    public RescueHook(Listener source) {
        this.source = source;
    }

    /** 退场和换轮时同时撤销预判、命中和持续伤害 */
    public void reset() {
        target = null;
        motion = null;
        left = null;
        right = null;
        caughtAt = null;
        lastContact = null;
        source.hooks.clear();
    }

    /** 抬腕时测量速度，出绳后两条轨迹固定。只有抓到人才开始计算持续伤害 */
    public void tick(ServerLevel level, StationLayout deck, ServerPlayer nearest, int age) {
        if (age < AIM - WINDUP) {
            return;
        }
        if (age <= AIM) {
            aim(deck, nearest, age);
        } else if (age == STRIKE && left != null && source.shots.count() == 0) {
            strike(level, deck);
        } else if (age > STRIKE && caughtAt != null) {
            hold(level, deck, age);
        }
    }

    /** 两个锁定点按机身的左右方向排序，避免目标换向时两根钢缆相互交叉 */
    private void aim(StationLayout deck, ServerPlayer player, int age) {
        if (target == null || !target.matches(player)) {
            target = new StationTarget(player);
            motion = new TargetMotion();
        }
        Vec3 direct = player.position();
        motion.observe(direct);
        if (age != AIM || !exposed(deck, player)) {
            return;
        }
        double yaw = Math.toRadians(source.getYRot());
        Vec3 across = new Vec3(Math.cos(yaw), 0, Math.sin(yaw));
        Vec3 lead = intercept(deck, direct, across);
        if (lead.subtract(direct).dot(across) < 0) {
            left = lead;
            right = direct;
        } else {
            left = direct;
            right = lead;
        }
        source.hooks.lock(left, right);
        source.playSound(SoundEvents.COPPER_BULB_TURN_ON, 1.2F, 0.78F);
    }

    /** 没有足够的移动趋势时，副钩封住旁边一条路线，不和原位钩叠在一起 */
    private Vec3 intercept(StationLayout deck, Vec3 direct, Vec3 across) {
        Vec3 travel = motion.lead(FLIGHT);
        // 高桥上沿桥身拦截，不能把第二个目标投到桥板的背面
        if (direct.y - source.getY() > StationLayout.RISE + 1.5) {
            across = deck.alongBridge();
            travel = across.scale(travel.dot(across));
        }
        Vec3 forecast = direct.add(travel);
        if (travel.lengthSqr() >= SIDE_STEP * SIDE_STEP && deck.onDeck(BlockPos.containing(forecast))) {
            return forecast;
        }
        Vec3 offset = across.scale(SIDE_STEP);
        if (travel.dot(across) < 0) {
            offset = offset.scale(-1);
        }
        Vec3 beside = direct.add(offset);
        if (!deck.onDeck(BlockPos.containing(beside))) {
            beside = direct.subtract(offset);
        }
        return beside;
    }

    /** 两个命中区分别判断，只有离玩家最近的那只钩爪结算一次初伤和拉力 */
    private void strike(ServerLevel level, StationLayout deck) {
        ServerPlayer player = victim(level, deck);
        if (player == null) {
            return;
        }
        Vec3 feet = player.position();
        int side = LEFT;
        double distance = feet.distanceToSqr(left);
        if (feet.distanceToSqr(right) < distance) {
            side = RIGHT;
            distance = feet.distanceToSqr(right);
        }
        if (distance > TOLERANCE * TOLERANCE) {
            return;
        }
        Vec3 offset = source.position().subtract(feet);
        Vec3 direction = new Vec3(offset.x, 0, offset.z).normalize();
        Vec3 pull = direction.scale(FORCE).add(0, LIFT, 0);
        if (damage(level, player, DAMAGE, pull) && player.isAlive()) {
            caughtAt = feet;
            lastContact = feet;
            source.hooks.grip(side, player.getId());
            source.playSound(SoundEvents.IRON_TRAPDOOR_CLOSE, 1.2F, 0.72F);
        }
    }

    /** 命中后每半秒收紧一次，侧向挣脱、躲进掩体或离开场地会立刻断开 */
    private void hold(ServerLevel level, StationLayout deck, int age) {
        ServerPlayer player = victim(level, deck);
        if (player == null || escaped(player.position())) {
            release(age);
            return;
        }
        lastContact = player.position();
        int elapsed = age - STRIKE;
        if (elapsed % PULSE_TICKS == 0 && elapsed <= HOLD_TICKS) {
            if (damage(level, player, PULSE_DAMAGE, Vec3.ZERO)) {
                player.playSound(SoundEvents.ARMOR_EQUIP_CHAIN.value(), 1, 0.85F);
            }
        }
        if (elapsed >= HOLD_TICKS || !player.isAlive()) {
            release(age);
        }
    }

    /** 沿缆绳被拽近和向下跌落不会自行挣脱，只有横向偏离或向外拉远才会挣开 */
    private boolean escaped(Vec3 current) {
        Vec3 offset = caughtAt.subtract(source.position());
        Vec3 along = new Vec3(offset.x, 0, offset.z).normalize();
        Vec3 delta = current.subtract(caughtAt);
        double across = delta.x * along.z - delta.z * along.x;
        return Math.abs(across) > BREAK_DISTANCE || delta.dot(along) > BREAK_DISTANCE;
    }

    /** 收回起点取最后一次有效接触位置，不让钩爪瞬移回发射时的瞄准点 */
    private void release(int age) {
        source.hooks.release(age, lastContact);
        caughtAt = null;
        lastContact = null;
    }

    /** 不追索其他玩家，重新检查目标是否仍在场内且能被看到 */
    private ServerPlayer victim(ServerLevel level, StationLayout deck) {
        ServerPlayer player = target.find(level);
        if (player == null || player.isCreative() || !source.nearby(player) || !exposed(deck, player)) {
            return null;
        }
        return player;
    }

    /** 立柱、值班室和吊篮都能中断钩索 */
    private boolean exposed(StationLayout deck, ServerPlayer player) {
        return deck.onFoot(player) && source.hasLineOfSight(player);
    }

    /** 保留命中前的移动来抵消原版向外的击退，只有首次接触附带拉力 */
    private boolean damage(ServerLevel level, ServerPlayer player, float amount, Vec3 pull) {
        Vec3 movement = player.getDeltaMovement();
        if (!player.hurtServer(level, source.damageSources().mobAttack(source), amount)) {
            return false;
        }
        player.setDeltaMovement(movement.add(pull));
        player.syncVelocity = true;
        return true;
    }
}
