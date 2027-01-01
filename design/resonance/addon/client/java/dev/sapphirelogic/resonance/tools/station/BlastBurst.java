package dev.sapphirelogic.resonance.tools.station;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.phys.Vec3;

/** 破拆弹落地后沿折线向上撕开几股火光，关闭粒子时仍能看清爆心 */
final class BlastBurst implements SubmitNodeCollector.CustomGeometryRenderer {
    static final int LENGTH = 13;
    private static final int[] SIGNS = {-1, 1};
    private static final int SCARLET = 0xFB1532;
    private static final int ORANGE = 0xFF7928;
    private static final int HOT = 0xFFF4A7;
    private final Vec3 center;
    private final double time;

    /** 爆心使用结算位置，时间从实际落地刻开始 */
    BlastBurst(Vec3 center, double elapsed) {
        this.center = center;
        time = elapsed / LENGTH;
    }

    /** 初始闪光集中在地面，随后碎片向四角飞出，中间的火柱收细并消散 */
    @Override
    public void render(PoseStack.Pose pose, VertexConsumer buffer) {
        double remaining = 1 - time;
        double travel = 1 - remaining * remaining;
        double height = 0.65 + travel * 5.6;
        double width = (1.2 + travel) * remaining;
        Vec3 base = center.add(0, time * time * 2.6, 0);
        plume(pose, buffer, base, center.add(0.36, height, -0.28), width, SCARLET);
        plume(pose, buffer, base, center.add(-0.27, height * 0.94, 0.45), width * 0.72, ORANGE);
        for (int east : SIGNS) {
            for (int south : SIGNS) {
                double reach = 2.4 * travel;
                double lift = remaining * 2.6 + 0.55 * (east + south);
                Vec3 edge = center.add(east * reach, lift + 0.85, south * reach * 0.87);
                Vec3 seed = center.lerp(edge, time);
                plume(pose, buffer, seed, edge, remaining * 0.52, ORANGE);
            }
        }
    }

    /** 四块三角面汇向尖端，白热的底边逐渐过渡到红色透明边缘 */
    private void plume(PoseStack.Pose pose, VertexConsumer buffer, Vec3 base, Vec3 end, double width, int tint) {
        int opacity = (int) (220 * (1 - time));
        int baseColor = opacity << 24 | HOT;
        int endColor = opacity << 24 | tint;
        for (int east : SIGNS) {
            for (int south : SIGNS) {
                vertex(pose, buffer, base.add(east * width, 0, 0), baseColor);
                vertex(pose, buffer, base.add(0, 0, south * width), endColor);
                vertex(pose, buffer, end, endColor);
                vertex(pose, buffer, end, endColor);
            }
        }
    }

    /** 顶点已换成相机附近的局部坐标 */
    private void vertex(PoseStack.Pose pose, VertexConsumer buffer, Vec3 point, int color) {
        buffer.addVertex(pose, (float) point.x, (float) point.y, (float) point.z).setColor(color);
    }
}
