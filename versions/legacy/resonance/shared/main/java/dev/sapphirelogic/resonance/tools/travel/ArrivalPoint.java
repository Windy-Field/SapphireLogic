package dev.sapphirelogic.resonance.tools.travel;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;

/** 旧版把目标世界和落点分别传给玩家，回程仍然保留朝向和床位 */
final class ArrivalPoint {
    private final Vec3 feet;
    private final float yaw;

    /** 只记录已检查过的站立位置，避免多名旅客共用一个目的地 */
    ArrivalPoint(Vec3 feet, float yaw) {
        this.feet = feet;
        this.yaw = yaw;
    }

    /** 让原版判断睡床和重生点是否仍然有效 */
    static Vec3 bed(ServerPlayer player, ServerLevel target, BlockPos bed) {
        DimensionTransition spawn = player.findRespawnPositionAndUseSpawnBlock(false, DimensionTransition.DO_NOTHING);
        if (spawn.missingRespawnBlock() || spawn.newLevel() != target) {
            return null;
        }
        return spawn.pos();
    }

    /** 通过原版玩家传送同步客户端，清除旧世界的下落速度 */
    boolean move(ServerPlayer player, ServerLevel target) {
        player.teleportTo(target, feet.x, feet.y, feet.z, yaw, 0);
        if (player.level() != target) {
            return false;
        }
        player.setDeltaMovement(Vec3.ZERO);
        player.resetFallDistance();
        return true;
    }
}
