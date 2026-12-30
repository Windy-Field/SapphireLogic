package dev.sapphirelogic.resonance.tools.model;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** 每个颜色在同一张像素纹理上占 64 × 32 像素，坐标以十六分之一格为单位 */
public final class Blocks {
    public static final int CREAM = 0;
    public static final int IVORY = 1;
    public static final int SAND = 2;
    public static final int HONEY = 3;
    public static final int CINNAMON = 4;
    public static final int FAWN = 5;
    public static final int CHESTNUT = 6;
    public static final int EAR = 7;
    public static final int HOOF = 8;
    public static final int NAVY = 9;
    public static final int INK = 10;
    public static final int EYE = 11;
    public static final int COBALT = 12;
    public static final int BLUE = 13;
    public static final int SKY = 14;
    public static final int ICE = 15;
    public static final int COPPER = 16;
    public static final int BRASS = 17;
    public static final int RUST = 18;
    public static final int BRONZE = 19;
    public static final int OXIDE = 20;
    public static final int MINT = 21;
    public static final int TEAL = 22;
    public static final int SEAM = 23;
    public static final int AMBER = 24;
    public static final int GOLD = 25;
    public static final int LIGHT = 26;
    public static final int BUTTER = 27;
    public static final int VIOLET = 28;
    public static final int LILAC = 29;
    public static final int INDIGO = 30;
    public static final int LIGHTNING = 31;

    private final CubeListBuilder cubes = CubeListBuilder.create();

    private final PlateSpacing layers;

    /** 普通模型保留原来的全部尺寸 */
    public Blocks() {
        this(null);
    }

    /** 一组共用转轴的甲片只在烘焙时比较一次表面 */
    private Blocks(PlateSpacing layers) {
        this.layers = layers;
    }

    /** 叠甲按装配顺序分出前后层，单层零件的位置不变 */
    public static Blocks layered() {
        return new Blocks(new PlateSpacing());
    }

    /** 指定颜色、左上角和长宽高，加入一个方体 */
    public void box(int color, float x, float y, float z, float width, float height, float depth) {
        if (2 * (width + depth) > 64 || height + depth > 32) {
            throw new IllegalArgumentException("模型超出纹理格");
        }
        cubes.texOffs(color % 4 * 64, color / 4 * 32);
        CubeDeformation offset = CubeDeformation.NONE;
        if (layers != null) {
            offset = layers.place(x, y, z, width, height, depth);
        }
        cubes.addBox(x, y, z, width, height, depth, offset);
    }

    /** 将左右对称的零件放到指定一侧，避免宽度导致的偏移 */
    public void side(int sign, int color, float x, float y, float z, float width, float height, float depth) {
        float left = x;
        if (sign < 0) {
            left = -x - width;
        }
        box(color, left, y, z, width, height, depth);
    }

    /** 把一组零件挂到同一关节上，返回关节以便继续添加子零件 */
    public PartDefinition attach(PartDefinition parent, String name, float x, float y, float z) {
        return attach(parent, name, x, y, z, 0);
    }

    /** 齿轮和钟盘的刻度绕轴排列，安装时先把每一片转到自己的角度 */
    public PartDefinition attach(PartDefinition parent, String name, float x, float y, float z, float roll) {
        return attach(parent, name, x, y, z, 0, 0, roll);
    }

    /** 护肩和面甲沿机身弧度安装，三个角度分别控制俯仰、朝向和左右倾斜 */
    public PartDefinition attach(PartDefinition parent, String name, float x, float y, float z,
                                 float pitch, float yaw, float roll) {
        PartPose pose = PartPose.offsetAndRotation(x, y, z, pitch, yaw, roll);
        return parent.addOrReplaceChild(name, cubes, pose);
    }
}
