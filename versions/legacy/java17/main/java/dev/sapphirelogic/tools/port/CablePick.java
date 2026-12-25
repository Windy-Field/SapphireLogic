package dev.sapphirelogic.tools.port;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/** 按视线寻找最近的线段，剪刀有稍宽的选框，玩家仍能从线中穿过 */
public final class CablePick {
    private static final double RADIUS = 0.075;
    private final Vec3 eye;
    private final Vec3 end;
    private Cable selected;
    private Vec3 point;

    /** 旧版按创造和生存模式提供默认方块交互距离 */
    private static double reach(Player player) {
        if (player.getAbilities().instabuild) {
            return 5.0;
        }
        return 4.5;
    }

    /** 视线在第一个方块表面停止，不能隔墙剪线 */
    public CablePick(Player player) {
        eye = player.getEyePosition();
        end = player.pick(reach(player), 1, false).getLocation();
    }

    /** 服务器根据当前世界重算路径，不信任客户端指定的端点 */
    static CablePick find(Player player, CableBook book) {
        CablePick pick = new CablePick(player);
        int radius = 1 + SectionPos.blockToSectionCoord((int) reach(player));
        for (Cable cable : book.nearby(player.chunkPosition(), radius)) {
            CablePath path = CablePath.route(player.level(), cable);
            if (path != null) {
                pick.test(cable, path);
            }
        }
        return pick;
    }

    /** 一根线分成多段，倾斜看向交叉口时只选最靠近玩家的一段 */
    public void test(Cable cable, CablePath path) {
        if (path.problem() != null) {
            return;
        }
        for (CablePath.Part part : path.parts) {
            AABB segment = new AABB(part.from, part.to).inflate(RADIUS);
            Optional<Vec3> hit = segment.clip(eye, end);
            if (hit.isEmpty()) {
                continue;
            }
            Vec3 contact = hit.get();
            if (point == null || eye.distanceToSqr(contact) < eye.distanceToSqr(point)) {
                selected = cable;
                point = contact;
            }
        }
    }

    /** 没有命中时返回空值，让剪刀继续处理原版操作 */
    public Cable cable() {
        return selected;
    }

    /** 剪断处用于权限检查和返还材料 */
    BlockPos position() {
        return BlockPos.containing(point);
    }
}
