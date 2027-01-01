package dev.sapphirelogic.resonance.tools.combat;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** 骑士移动时要给整个肩甲留出空间，不能只看脚下一个点 */
final class BlockedPath {
    /** 把障碍向外扩半个身位，再检查机身中心的行进线是否穿过它 */
    static boolean hits(AABB body, Vec3 move, List<AABB> obstacles) {
        Vec3 start = body.getCenter();
        Vec3 finish = start.add(move);
        double width = body.getXsize() / 2;
        double height = body.getYsize() / 2;
        double depth = body.getZsize() / 2;
        for (AABB obstacle : obstacles) {
            AABB margin = obstacle.inflate(width, height, depth).deflate(0.000001);
            if (margin.contains(start) || margin.contains(finish) || margin.clip(start, finish).isPresent()) {
                return true;
            }
        }
        return false;
    }
}
