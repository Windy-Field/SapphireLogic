package dev.sapphirelogic.resonance.tools.engineering;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.core.Direction;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 以像素为单位装配刚性零件。所有固定夹角在资源加载时算好，渲染时只转动整件 */
public final class MachineMesh {
    private static final int SIDES = 8;
    private static final Set<Direction> BOX_FACES = EnumSet.allOf(Direction.class);
    // 轮箍左右与下一段共边，内部没有需要绘制的封口
    private static final Set<Direction> RIM_FACES = EnumSet.of(Direction.UP, Direction.DOWN, Direction.NORTH, Direction.SOUTH);
    private final List<Piece> pieces = new ArrayList<>();

    /** 木板、轴套和铆钉使用普通长方体 */
    public void box(int color, float x, float y, float z, float width, float height, float depth) {
        pieces.add(new Piece(color, x, y, z, width, height, depth, false));
    }

    /** 镜像摆放对称零件，左右两侧共用一组尺寸 */
    public void side(int sign, int color, float x, float y, float z, float width, float height, float depth) {
        float left = x;
        if (sign < 0) {
            left = -x - width;
        }
        box(color, left, y, z, width, height, depth);
    }

    /** 内外两条直边到轮心的距离决定一段梯形轮箍的宽度 */
    public void band(int color, float inner, float outer, float center, float depth) {
        pieces.add(new Piece(color, 0, inner, center - depth / 2, 0, outer - inner, depth, true));
    }

    /** 静止零件与普通叶片共用装配方法 */
    static ModelPart bake(int divisions, MachineMesh[] sections) {
        return new MachineMesh().wheel(divisions, sections);
    }

    /** 叶轮让所有扇叶与轮心保持同一转角 */
    public ModelPart wheel(int divisions, MachineMesh[] sections) {
        var cubes = new ArrayList<ModelPart.Cube>();
        append(cubes, new WheelSlice(0, 1));
        for (int index = 0; index < divisions; index = index + 1) {
            MachineMesh section = sections[index % sections.length];
            section.append(cubes, new WheelSlice(index, divisions));
        }
        return new ModelPart(List.copyOf(cubes), Map.of());
    }

    /** 每条直边的水斗居中，两条边之间的折角装一根辐条和一块铜包角 */
    public ModelPart octagon(MachineMesh edge, MachineMesh joint, int boards) {
        var cubes = new ArrayList<ModelPart.Cube>();
        append(cubes, new WheelSlice(0, 1));
        for (int index = 0; index < SIDES; index = index + 1) {
            // 大水轮一条边有数块木板，板缝只分纹理，不改变直边的方向
            for (int panel = 0; panel < boards; panel = panel + 1) {
                edge.append(cubes, new WheelSlice(index, SIDES, panel, boards));
            }
            int corner = index * 2 + 1;
            joint.append(cubes, new WheelSlice(corner, SIDES * 2));
        }
        return new ModelPart(List.copyOf(cubes), Map.of());
    }

    /** 直边分板时只分轮箍，水斗等配件只安装一次 */
    private void append(List<ModelPart.Cube> cubes, WheelSlice slice) {
        for (Piece piece : pieces) {
            if (slice.panel > 0 && !piece.band) {
                continue;
            }
            var cube = piece.create(slice);
            if (slice.rotated || piece.band) {
                slice.place(cube, piece.band);
            }
            cubes.add(cube);
        }
    }

    /** 材质四周留有重复的边缘，缩小采样时也不会串入邻近的颜色 */
    private static final class Piece {
        private final int color;
        private final float x;
        private final float y;
        private final float z;
        private final float width;
        private final float height;
        private final float depth;
        private final boolean band;

        /** 把颜色、起点和尺寸保存在一起，轮箍还能按切片去掉不可见的端面 */
        private Piece(int color, float x, float y, float z, float width, float height, float depth, boolean band) {
            this.color = color;
            this.x = x;
            this.y = y;
            this.z = z;
            this.width = width;
            this.height = height;
            this.depth = depth;
            this.band = band;
        }

        /** 使用原版立方体的纹理展开方式，只为轮箍去掉不可见的两个端面 */
        ModelPart.Cube create(WheelSlice slice) {
            float left = x;
            float span = width;
            Set<Direction> faces = BOX_FACES;
            if (band) {
                float half = slice.halfWidth(y + height);
                left = -half;
                span = half * 2;
                faces = RIM_FACES;
            }
            if (span <= 0 || height <= 0 || depth <= 0 || 2 * (span + depth) > 64 || height + depth > 32) {
                throw new IllegalArgumentException("机械零件的尺寸超出材质格");
            }
            int u = color % WorksTexture.COLUMNS * WorksTexture.WIDTH + WorksTexture.WIDTH / 4;
            int v = color / WorksTexture.COLUMNS * WorksTexture.HEIGHT + WorksTexture.HEIGHT / 4;
            return new ModelPart.Cube(u, v, left, y, z, span, height, depth,
                    0, 0, 0, false, WorksTexture.SIZE, WorksTexture.SIZE, faces);
        }
    }
}
