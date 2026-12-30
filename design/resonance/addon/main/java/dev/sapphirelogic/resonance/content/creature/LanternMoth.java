package dev.sapphirelogic.resonance.content.creature;

import dev.sapphirelogic.resonance.tools.creature.Family;
import dev.sapphirelogic.resonance.tools.creature.ValeAnimal;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** 灯绒蛾在草丛附近盘旋，看到有人提灯时飞向灯光 */
public final class LanternMoth extends ValeAnimal {
    private static final Family FAMILY = new Family("lantern_moth", 0.63F, 0.45F, 0.24F);
    private static final double LURE_DISTANCE = 12.0;
    private static final int SEARCH_INTERVAL = 10;
    private Player guide;
    private Vec3 destination;

    /** 让蛾离开地面，飞行高度由下方地形决定 */
    public LanternMoth(EntityType<LanternMoth> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    /** 登记碰撞箱、生命值和移动速度 */
    public static void register() {
        FAMILY.register(LanternMoth::new, 6.0, 0.23);
    }

    /** 以有限加速度接近目标，遇到障碍物时向上绕行 */
    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        // 用命令召唤时，原版会从标签重新读取重力开关
        if (!isNoGravity()) {
            setNoGravity(true);
        }
        if ((tickCount + getId()) % SEARCH_INTERVAL == 0 || (guide != null && !canFollow(guide))) {
            guide = findGuide(level);
            setBright(guide != null);
        }
        if (guide != null) {
            double phase = (tickCount + getId() * 11) * 0.045;
            destination = guide.position().add(1.45 * Math.cos(phase), 1.4, 1.45 * Math.sin(phase));
        } else if (destination == null || tickCount % 60 == 0 || horizontalCollision) {
            destination = nearbyFlower(level);
        }
        double bob = Math.sin(tickCount * 0.16) * 0.19;
        Vec3 difference = destination.add(0, bob, 0).subtract(position());
        double speed = Math.min(0.19, difference.length() * 0.18);
        Vec3 aim = difference.normalize().scale(speed);
        if (horizontalCollision || isInWater() || onGround()) {
            aim = new Vec3(aim.x * 0.4, 0.17, aim.z * 0.4);
        }
        Vec3 velocity = getDeltaMovement().lerp(aim, 0.32);
        setDeltaMovement(velocity);
        if (velocity.horizontalDistanceSqr() > 0.0004) {
            float yaw = (float) Math.toDegrees(Math.atan2(-velocity.x, velocity.z));
            setYRot(yaw);
            setYBodyRot(yaw);
            setYHeadRot(yaw);
        }
        resetFallDistance();
    }

    /** 两手都能提灯，旁观者不会吸引野外生物 */
    private boolean canFollow(Player player) {
        if (player == null || player.level() != level() || !player.isAlive() || player.isSpectator()) {
            return false;
        }
        if (distanceToSqr(player) > LURE_DISTANCE * LURE_DISTANCE) {
            return false;
        }
        return player.isHolding(Items.LANTERN) || player.isHolding(Items.SOUL_LANTERN);
    }

    /** 选择看得到且离自己最近的持灯者 */
    private Player findGuide(ServerLevel level) {
        Player target = null;
        double nearest = LURE_DISTANCE * LURE_DISTANCE;
        for (Player player : level.players()) {
            if (!canFollow(player)) {
                continue;
            }
            double distance = distanceToSqr(player);
            if (distance <= nearest && hasLineOfSight(player)) {
                nearest = distance;
                target = player;
            }
        }
        return target;
    }

    /** 每次只在附近已加载的小范围内找一个接近地表的空位 */
    private Vec3 nearbyFlower(ServerLevel level) {
        int east = random.nextInt(7) - 3;
        int south = random.nextInt(7) - 3;
        BlockPos landing = blockPosition().offset(east, 2, south);
        if (!level.isLoaded(landing)) {
            return position();
        }
        for (int step = 0; step < 6; step = step + 1) {
            if (!level.getBlockState(landing.below()).isAir()) {
                break;
            }
            landing = landing.below();
        }
        if (!level.isEmptyBlock(landing) || !level.isEmptyBlock(landing.above())) {
            return position().add(0, 0.35, 0);
        }
        return Vec3.atCenterOf(landing).add(0, random.nextDouble() * 0.8, 0);
    }
}
