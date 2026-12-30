package dev.sapphirelogic.resonance.tools.engineering;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** 装配旋转部件使用的材质、分度和光照，单位与方块模型相同，每格十六像素 */
public final class Foundry {
    public static final int IRON = 0;
    public static final int RIM = 1;
    public static final int BRASS = 2;
    public static final int COPPER = 3;
    public static final int OAK = 4;
    public static final int WALNUT = 5;
    public static final int SHADOW = 6;
    public static final int EDGE = 7;
    public static final int SEA = 8;
    public static final int PATINA = 9;
    public static final int GLASS = 10;
    public static final int SILVER = 11;
    public static final int STONE = 12;
    public static final int GRIT = 13;
    public static final int LEATHER = 14;
    public static final int AMETHYST = 15;
    public static final int SAPPHIRE = 16;
    public static final int AQUA = 17;
    public static final int ICE = 18;
    public static final int MIDNIGHT = 19;
    public static final int VIOLET = 20;
    public static final int LILAC = 21;
    private static final int DIVISIONS = 16;
    private static final RenderType MATERIAL = RenderTypes.entityCutoutCull(WorksTexture.ID);
    private final PoseStack stack;
    private final SubmitNodeCollector output;
    private final int light;

    /** 一个绘制上下文只负责当前画面中的一台机器 */
    public Foundry(PoseStack stack, SubmitNodeCollector output, int light) {
        this.stack = stack;
        this.output = output;
        this.light = light;
    }

    /** 只提亮发光零件，机壳、金属与环境仍使用原有光照 */
    public Foundry lit(int emission) {
        int glow = net.minecraft.util.LightCoordsUtil.lightCoordsWithEmission(light, emission);
        return new Foundry(stack, output, glow);
    }

    /** 绘制不转动的零件，允许升降和往复运动 */
    public void draw(ModelPart part, float x, float y, float z) {
        spin(part, x, y, z, Axis.ZP, 0);
    }

    /** 从像素坐标换到世界坐标，在指定轴心旋转已经烘焙好的模型 */
    public void spin(ModelPart part, float x, float y, float z, Axis axis, float angle) {
        stack.pushPose();
        stack.translate(x / 16, y / 16, z / 16);
        if (angle != 0) {
            stack.rotateDegrees(axis, angle);
        }
        output.submitModelPart(part, stack, MATERIAL, light, OverlayTexture.NO_OVERLAY, null);
        stack.popPose();
    }

    /** 将一组方体烘焙为一个零件，材料表在资源重载后重新读取 */
    public static ModelPart bake(MachineMesh part) {
        return MachineMesh.bake(1, new MachineMesh[]{part});
    }

    /** 按圆周交替装配两种辐条 */
    public static ModelPart ring(MachineMesh even, MachineMesh odd) {
        return ring(DIVISIONS, new MachineMesh[]{even, odd});
    }

    /** 所有扇区只在创建渲染器时拼成一件 */
    public static ModelPart ring(int divisions, MachineMesh[] parts) {
        return MachineMesh.bake(divisions, parts);
    }

    /** 近处转轴绘制铜箍和木芯，远处只保留主体轮廓 */
    public static ModelPart axle() {
        return bake(shaft(true));
    }

    /** 稍微收短木纹和箍边，避免它们的端面与轴心重叠 */
    public static MachineMesh shaft(boolean detail) {
        MachineMesh axle = new MachineMesh();
        axle.box(WALNUT, -2.4F, -2.4F, -8, 4.8F, 4.8F, 16);
        if (!detail) {
            return axle;
        }
        axle.box(OAK, -2, 2.35F, -7.82F, 4, 0.34F, 15.64F);
        axle.box(SHADOW, 2.32F, -1.8F, -7.8F, 0.32F, 3.6F, 15.6F);
        for (float end : new float[]{-6.5F, 5.0F}) {
            axle.box(COPPER, -2.75F, -2.75F, end, 5.5F, 5.5F, 1.45F);
            axle.box(BRASS, -1, 2.66F, end + 0.12F, 2, 0.39F, 1.21F);
        }
        return axle;
    }
}
