package dev.sapphirelogic.resonance.tools.engineering;

import net.minecraft.client.model.geom.ModelPart;
import org.joml.Vector3f;

/** 资源加载时计算一块木板的固定朝向与两端坐标。相邻板共用端点，不叠面也不漏光 */
final class WheelSlice {
    final int panel;
    final boolean rotated;
    private final float cosine;
    private final float sine;
    private final float slope;
    private final float leftX;
    private final float leftY;
    private final float rightX;
    private final float rightY;

    /** 普通叶片和轴承只需要确定朝向 */
    WheelSlice(int index, int count) {
        this(index, count, 0, 1);
    }

    /** 等分直边，首尾端点取自同一对多边形顶点 */
    WheelSlice(int index, int count, int panel, int boards) {
        this.panel = panel;
        this.rotated = count > 1;
        double half = Math.PI / count;
        double middle = 2 * index * half;
        cosine = (float) Math.cos(middle);
        sine = (float) Math.sin(middle);
        slope = (float) (Math.tan(half) / boards);

        // 一块板只有左右两个端点，不会因为贴图分块而增加折角
        double left = (2 * index + 1) * half;
        double right = Math.floorMod(2 * index - 1, 2 * count) * half;
        double reach = 1 / Math.cos(half);
        double xLeft = -Math.sin(left) * reach;
        double yLeft = Math.cos(left) * reach;
        double xRight = -Math.sin(right) * reach;
        double yRight = Math.cos(right) * reach;
        leftX = split(xLeft, xRight, panel, boards);
        leftY = split(yLeft, yRight, panel, boards);
        rightX = split(xLeft, xRight, panel + 1, boards);
        rightY = split(yLeft, yRight, panel + 1, boards);
    }

    /** 在线段两端之间等距取材质接缝，相邻板用同一个分点编号 */
    private static float split(double from, double to, int index, int count) {
        double distance = to - from;
        return (float) (from + distance * index / count);
    }

    /** 外沿的半宽是外接梯形上边的一半 */
    float halfWidth(float outer) {
        return slope * outer;
    }

    /** 将独立方体的顶点和法线转换到整轮坐标系，不改变共享贴图 */
    void place(ModelPart.Cube cube, boolean band) {
        for (int index = 0; index < cube.polygons.length; index = index + 1) {
            var face = cube.polygons[index];
            var vertices = face.vertices();
            for (int corner = 0; corner < vertices.length; corner = corner + 1) {
                vertices[corner] = position(vertices[corner], band);
            }
            var normal = face.normal();
            float x = normal.x() * cosine - normal.y() * sine;
            float y = normal.y() * cosine + normal.x() * sine;
            cube.polygons[index] = new ModelPart.Polygon(vertices, new Vector3f(x, y, normal.z()));
        }
    }

    /** 轮箍内边按比例收窄，其余零件只旋转、不变形 */
    private ModelPart.Vertex position(ModelPart.Vertex corner, boolean band) {
        float x = corner.x() * cosine - corner.y() * sine;
        float y = corner.y() * cosine + corner.x() * sine;
        if (band && corner.x() < 0) {
            x = leftX * corner.y();
            y = leftY * corner.y();
        } else if (band) {
            x = rightX * corner.y();
            y = rightY * corner.y();
        }
        return new ModelPart.Vertex(x, y, corner.z(), corner.u(), corner.v());
    }
}
