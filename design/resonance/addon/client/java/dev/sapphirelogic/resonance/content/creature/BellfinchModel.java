package dev.sapphirelogic.resonance.content.creature;

import dev.sapphirelogic.resonance.tools.model.AnimalView;
import dev.sapphirelogic.resonance.tools.model.Appearance;
import dev.sapphirelogic.resonance.tools.model.Blocks;
import dev.sapphirelogic.resonance.tools.model.WingedModel;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

import static dev.sapphirelogic.resonance.tools.model.Blocks.*;

/** 暮铃雀带两根冠羽、奶白色腹羽和分叉的蓝尾，停在花前会低头吸蜜 */
public final class BellfinchModel extends WingedModel {
    /** 关节与纹理由飞鸟模型统一装配 */
    public BellfinchModel() {
        super(shape());
    }

    /** 肩部挂翅膀，背部短圆，尾羽向外分叉 */
    private static MeshDefinition shape() {
        MeshDefinition mesh = new MeshDefinition();
        Blocks trunk = new Blocks();
        trunk.box(VIOLET, -2.7F, -2.2F, -3, 5.4F, 4, 6.7F);
        trunk.box(CREAM, -2.1F, 0.8F, -3.2F, 4.2F, 2, 5.6F);
        trunk.box(GOLD, -1.45F, -0.75F, -3.38F, 2.9F, 2.2F, 0.9F);
        PartDefinition body = trunk.attach(mesh.getRoot(), "body", 0, 20, 0);
        Blocks face = new Blocks();
        face.box(LILAC, -2.5F, -2.5F, -4, 5, 4.7F, 4.5F);
        face.box(AMBER, -0.76F, 0.1F, -6.2F, 1.52F, 1, 2.3F);
        face.box(GOLD, -0.52F, 0.38F, -7.2F, 1.04F, 0.76F, 1.4F);
        Blocks fan = new Blocks();
        for (int side : new int[]{-1, 1}) {
            face.side(side, INK, 1.1F, -1, -4.16F, 1, 1.35F, 1.3F);
            face.side(side, IVORY, 1.12F, -1.06F, -4.22F, 0.47F, 0.51F, 0.3F);
            face.side(side, ICE, 1.31F, 0.55F, -4.09F, 1.2F, 0.64F, 1.55F);
            face.side(side, INDIGO, 0.38F, -3.7F, -1, 0.7F, 1.3F, 2.7F);
            fan.side(side, BLUE, 0.2F, -0.5F, 0, 1.6F, 1, 4.5F);
            fan.side(side, SKY, 0.62F, -0.43F, 4.4F, 1.2F, 0.83F, 1.55F);
            fan.side(side, ICE, 0.7F, -0.4F, 5.9F, 1.04F, 0.8F, 0.75F);
        }
        face.attach(body, "head", 0, -1.2F, -1.8F);
        fan.attach(body, "tail", 0, 0, 3.1F);
        wing(body, "left", 1);
        wing(body, "right", -1);
        return mesh;
    }

    /** 逐层缩短羽尖，让远处轮廓仍然清楚 */
    private static void wing(PartDefinition body, String name, int side) {
        Blocks wing = new Blocks();
        wing.side(side, INDIGO, 0, -0.65F, -2, 3, 1.3F, 5.6F);
        wing.side(side, BLUE, 3, -0.46F, -1.8F, 2.4F, 0.92F, 5);
        wing.side(side, SKY, 5.4F, -0.36F, -1.5F, 1.4F, 0.72F, 3.6F);
        wing.side(side, ICE, 6.8F, -0.24F, -0.65F, 1, 0.48F, 2);
        wing.attach(body, name, 2.3F * side, -0.9F, -0.5F);
    }

    /** 注册独有的模型与地面阴影 */
    public static void register() {
        AnimalView.register("bellfinch", BellfinchModel::new, 0.19F, 5);
    }

    /** 采蜜时增加振翅频率并朝下轻点花冠 */
    @Override
    public void setupAnim(Appearance state) {
        super.setupAnim(state);
        float rate = 1.16F;
        if (state.bright) {
            rate = 1.6F;
            head.xRot = 0.68F + 0.16F * (float) Math.sin(state.ageInTicks * 0.5);
        }
        spread(-0.17F + (float) Math.cos(state.ageInTicks * rate) * 0.78F);
    }
}
