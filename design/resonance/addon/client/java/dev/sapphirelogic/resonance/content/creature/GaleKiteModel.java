package dev.sapphirelogic.resonance.content.creature;

import dev.sapphirelogic.resonance.tools.model.AnimalView;
import dev.sapphirelogic.resonance.tools.model.Appearance;
import dev.sapphirelogic.resonance.tools.model.Blocks;
import dev.sapphirelogic.resonance.tools.model.WingedModel;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

import static dev.sapphirelogic.resonance.tools.model.Blocks.*;

/** 掠风隼的深蓝翼尖和白色眉纹让玩家在夜里也能辨认攻击方向 */
public final class GaleKiteModel extends WingedModel {
    /** 装配两个肩关节和尾翼 */
    public GaleKiteModel() {
        super(shape());
    }

    /** 胸前露出暖色的细羽，尾羽沿两侧伸出 */
    private static MeshDefinition shape() {
        MeshDefinition mesh = new MeshDefinition();
        Blocks torso = new Blocks();
        torso.box(NAVY, -4, -3.25F, -5, 8, 6.1F, 12.5F);
        torso.box(SAND, -3.8F, 0.5F, -5.2F, 7.6F, 3.2F, 9.5F);
        for (int side : new int[]{-1, 1}) {
            torso.side(side, COPPER, 1.9F, 2.85F, -3, 1.21F, 2.55F, 1.45F);
            torso.side(side, HOOF, 1.81F, 4.8F, -3.85F, 1.6F, 0.98F, 2.8F);
            torso.side(side, CINNAMON, 2.4F, 1.93F, -5.33F, 0.75F, 1.31F, 0.41F);
        }
        PartDefinition body = torso.attach(mesh.getRoot(), "body", 0, 17.8F, 0);
        Blocks face = new Blocks();
        face.box(INDIGO, -3.4F, -3.1F, -5, 6.8F, 6.2F, 6.8F);
        face.box(CREAM, -3.14F, 0.7F, -5.13F, 6.28F, 2.55F, 4.7F);
        face.box(AMBER, -1.23F, -0.03F, -7, 2.46F, 1.78F, 2);
        face.box(HOOF, -0.84F, 0.55F, -7.74F, 1.68F, 2.25F, 1.2F);
        Blocks fan = new Blocks();
        for (int side : new int[]{-1, 1}) {
            face.side(side, GOLD, 1.22F, -1.45F, -5.13F, 1.64F, 1.92F, 1.15F);
            face.side(side, EYE, 1.53F, -1.13F, -5.24F, 0.79F, 1.48F, 0.49F);
            face.side(side, IVORY, 0.71F, -1.95F, -5.36F, 2.83F, 0.84F, 2.81F);
            face.side(side, SKY, 3.07F, -1.6F, -3.6F, 0.61F, 1, 4.4F);
            fan.side(side, INK, 0, -0.6F, 0, 3.86F, 1.25F, 5.5F);
            fan.side(side, BLUE, 0.45F, -0.5F, 5.46F, 3.05F, 1, 2.8F);
            fan.side(side, ICE, 0.55F, -0.46F, 8.2F, 2.92F, 0.92F, 1);
        }
        face.attach(body, "head", 0, -1.5F, -4.46F);
        fan.attach(body, "tail", 0, -0.42F, 6.2F);
        wing(body, "left", 1);
        wing(body, "right", -1);
        return mesh;
    }

    /** 肩羽用两层颜色拼接，外侧的四支长羽逐渐变短 */
    private static void wing(PartDefinition body, String name, int side) {
        Blocks feathers = new Blocks();
        feathers.side(side, NAVY, 0, -1, -4.1F, 6.9F, 2, 9.4F);
        feathers.side(side, COBALT, 6.9F, -0.71F, -4.56F, 5.9F, 1.42F, 8.5F);
        feathers.side(side, IVORY, 5, -1.11F, -4.2F, 1.53F, 0.18F, 8);
        for (int row = 0; row < 4; row = row + 1) {
            float length = 7.5F - row;
            float back = -4.5F + row * 2.12F;
            feathers.side(side, INK, 12.68F, -0.52F, back, length, 1.04F, 1.93F);
            feathers.side(side, SKY, 12.63F + length, -0.48F, back, 1.51F, 0.96F, 1.9F);
        }
        feathers.attach(body, name, side * 3.5F, -1.35F, -0.44F);
    }

    /** 只在俯冲预警时提高模型最低亮度 */
    public static void register() {
        AnimalView.register("gale_kite", GaleKiteModel::new, 0.5F, 7);
    }

    /** 巡航时有节律地振翅，示警时平展，俯冲时向后收拢 */
    @Override
    public void setupAnim(Appearance state) {
        super.setupAnim(state);
        float angle = -0.16F + 0.34F * (float) Math.sin(state.ageInTicks * 0.37);
        if (state.bright) {
            angle = -0.26F;
            head.xRot = 0.43F;
            if (state.climb < -0.15F) {
                angle = -0.86F;
                head.xRot = 0.05F;
                tail.xRot = -0.22F;
            }
        }
        spread(angle);
    }
}
