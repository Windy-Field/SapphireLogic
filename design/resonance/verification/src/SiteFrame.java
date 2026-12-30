package dev.sapphirelogic.resonance.check;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Rotation;

/** 同一个本地坐标系供实地检查和相机使用，让测试跟随建筑旋转 */
class SiteFrame {
    final BlockPos origin;
    final Rotation turn;

    /** 保留原版结构记录中的地坪原点和朝向 */
    SiteFrame(BlockPos origin, Rotation turn) {
        this.origin = origin;
        this.turn = turn;
    }

    /** 将图纸上的格子转换成实际世界中的方块位置 */
    BlockPos at(int x, int y, int z) {
        BlockPos offset = new BlockPos(x, y, z);
        return origin.offset(offset.rotate(turn));
    }

    /** 根据站位、视线目标以及玩家眼高计算传送位置和俯仰角 */
    String pose(int x, int y, int z, int aimX, int aimY, int aimZ) {
        BlockPos eye = at(x, y, z);
        BlockPos delta = at(aimX, aimY, aimZ).subtract(eye);
        double horizontal = Math.hypot(delta.getX(), delta.getZ());
        double yaw = Math.toDegrees(Math.atan2(-delta.getX(), delta.getZ()));
        double pitch = Math.toDegrees(Math.atan2(1.62 - delta.getY(), horizontal));
        String center = (eye.getX() + 0.5) + " " + eye.getY() + " " + (eye.getZ() + 0.5);
        return center + " " + yaw + " " + pitch;
    }
}
