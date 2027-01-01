package dev.sapphirelogic.resonance.tools.combat;

import net.minecraft.core.Rotations;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** 早期客户端和服务端共用的动作时间、钩爪位置和近战范围 */
public final class StationData {
    /** 用原版网络标签传送完整的游戏刻数，老存档也能保留时序 */
    public static CompoundTag time(long tick) {
        CompoundTag value = new CompoundTag();
        value.putLong("tick", tick);
        return value;
    }

    /** 站内相对偏移都小于三百六十格，可以直接使用原版的三个浮点数字段 */
    public static Rotations offset(Vec3 point) {
        return new Rotations((float) point.x, (float) point.y, (float) point.z);
    }

    /** 取碰撞箱上离玩家眼睛最近的点，避免按大型守卫的中心误判距离 */
    public static double distanceSquared(AABB box, Vec3 eye) {
        double x = Mth.clamp(eye.x, box.minX, box.maxX);
        double y = Mth.clamp(eye.y, box.minY, box.maxY);
        double z = Mth.clamp(eye.z, box.minZ, box.maxZ);
        return eye.distanceToSqr(x, y, z);
    }
}
