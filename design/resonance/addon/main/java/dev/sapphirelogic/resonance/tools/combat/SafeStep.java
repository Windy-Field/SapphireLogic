package dev.sapphirelogic.resonance.tools.combat;

import dev.sapphirelogic.tools.wire.SapphireSignal;
import dev.sapphirelogic.tools.wire.WireCover;
import dev.sapphirelogic.tools.wire.WireShock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** 从骑士脚下向外找最近的安全落点，脚掌边缘也必须离开通电裸线 */
public final class SafeStep {
    public static final double SPEED = 0.34;
    private static final int RANGE = 5;
    private static final int RETRY_DELAY = 16;
    private static final int[] OFFSETS = {-1, 0, 1};
    private final Mob knight;
    private Vec3 goal;
    private boolean moving;
    private int retryAt;
    private int reactUntil;

    /** 目标只属于当前骑士，其他锻场的地线不会干扰它 */
    public SafeStep(Mob knight) {
        this.knight = knight;
    }

    /** 等真正扣到生命值再躲，避免在本刻处理脚下导线之前就跨上旁边的盖板 */
    public void shocked() {
        reactUntil = knight.tickCount + WireShock.INTERVAL;
    }

    /** 先检查近处四面和斜角，绕不过去时稍后重新选路 */
    public boolean needed(ServerLevel level, BlockPos center, double limit) {
        if (knight.tickCount >= reactUntil || knight.tickCount < retryAt) {
            return false;
        }
        if (!WireShock.hazardous(level, WireShock.contactBox(knight))) {
            return false;
        }
        retryAt = knight.tickCount + RETRY_DELAY;
        for (int distance = 1; distance <= RANGE; distance = distance + 1) {
            for (int x : OFFSETS) {
                for (int z : OFFSETS) {
                    if (x == 0 && z == 0) {
                        continue;
                    }
                    Vec3 direction = new Vec3(x, 0, z).normalize();
                    Vec3 step = direction.scale(distance);
                    if (safe(level, center, limit, step)) {
                        goal = knight.position().add(step);
                        moving = false;
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /** 只沿水平方向侧移，离开带电区域时马上停步 */
    public boolean finished(ServerLevel level) {
        if (goal == null || !WireShock.hazardous(level, WireShock.contactBox(knight))) {
            return true;
        }
        Vec3 offset = goal.subtract(knight.position());
        // 撞柱后紧接着触电时，上一刻的碰撞不能取消刚选好的撤离方向
        if (offset.horizontalDistance() < 0.12 || moving && knight.horizontalCollision) {
            return true;
        }
        moving = true;
        double speed = Math.min(SPEED, offset.horizontalDistance());
        Vec3 direction = new Vec3(offset.x, 0, offset.z).normalize();
        knight.setDeltaMovement(direction.x * speed, knight.getDeltaMovement().y, direction.z * speed);
        return false;
    }

    /** 不穿墙、不跳下场地，也不为寻找安全点而加载区块 */
    private boolean safe(ServerLevel level, BlockPos center, double limit, Vec3 step) {
        Vec3 next = knight.position().add(step);
        Vec3 delta = next.subtract(Vec3.atBottomCenterOf(center));
        if (Math.abs(delta.x) > limit || Math.abs(delta.z) > limit) {
            return false;
        }
        BlockPos floor = BlockPos.containing(next).below();
        if (!SapphireSignal.loaded(level, floor) || level.isEmptyBlock(floor)) {
            return false;
        }
        AABB body = knight.getBoundingBox();
        if (WireShock.hazardous(level, WireShock.contactBox(knight).move(step))) {
            return false;
        }
        AABB path = body.expandTowards(step);
        if (level.noCollision(knight, path)) {
            return true;
        }
        // 铜甲骑士可以迈上盖板，立柱和低矮天花板仍会挡住整条移动路线
        AABB raised = path.move(0, WireCover.HEIGHT, 0);
        return level.noCollision(knight, raised);
    }
}
