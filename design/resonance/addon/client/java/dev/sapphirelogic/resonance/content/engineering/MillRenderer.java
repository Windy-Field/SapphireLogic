package dev.sapphirelogic.resonance.content.engineering;

import com.mojang.math.Axis;
import dev.sapphirelogic.resonance.tools.engineering.Foundry;
import dev.sapphirelogic.resonance.tools.engineering.MachineRenderer;
import dev.sapphirelogic.resonance.tools.engineering.MechanismState;
import dev.sapphirelogic.resonance.tools.engineering.MachineMesh;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

import static dev.sapphirelogic.resonance.tools.engineering.Foundry.*;

/** 磨坊以横轴带动水平磨盘，石面上留有十字铜钉和四道排粉槽 */
public final class MillRenderer extends MachineRenderer {
    private final ModelPart stone;
    private final ModelPart plain;
    private final ModelPart spindle;
    private final ModelPart grain;

    /** 侧面轮轴与顶部磨盘各自绕自己的中心旋转 */
    private MillRenderer(BlockEntityRendererProvider.Context context) {
        MachineMesh slab = new MachineMesh();
        slab.box(GRIT, -5.2F, -1.8F, -5.2F, 10.4F, 3.6F, 10.4F);
        slab.box(STONE, -5.05F, 1.73F, -5.05F, 10.1F, 0.32F, 10.1F);
        slab.box(SHADOW, -1.65F, 2, -1.65F, 3.3F, 0.55F, 3.3F);
        slab.box(COPPER, -1.2F, 2.5F, -1.2F, 2.4F, 0.7F, 2.4F);
        for (int side : new int[]{-1, 1}) {
            slab.side(side, RIM, 1.68F, 2.05F, -0.38F, 3.35F, 0.26F, 0.76F);
            slab.box(RIM, -0.38F, 2.05F, side * 3.38F - 1.69F, 0.76F, 0.26F, 3.38F);
            slab.side(side, BRASS, 3.4F, 2.05F, 3.4F, 0.96F, 0.28F, 0.96F);
        }
        stone = bake(slab);
        MachineMesh coarse = new MachineMesh();
        coarse.box(STONE, -5.2F, -1.8F, -5.2F, 10.4F, 3.86F, 10.4F);
        coarse.box(COPPER, -1.4F, 2.06F, -1.4F, 2.8F, 1.14F, 2.8F);
        plain = bake(coarse);
        MachineMesh shaft = new MachineMesh();
        shaft.box(WALNUT, -8.12F, -1.9F, -1.9F, 16.24F, 3.8F, 3.8F);
        spindle = bake(shaft);
        MachineMesh pile = new MachineMesh();
        pile.box(BRASS, -1.57F, -0.41F, -0.66F, 3.14F, 0.82F, 1.32F);
        grain = bake(pile);
    }

    /** 磨盘转速是主轴的两倍，出料时带动小铜舌上下摆动 */
    @Override
    protected void draw(Foundry view, MechanismState state) {
        float angle = state.degrees;
        if (state.front.getClockWise().getAxisDirection().getStep() < 0) {
            angle = -angle;
        }
        if (state.pixelSize < DETAIL_SIZE) {
            view.spin(plain, 0, 4.68F, 0, Axis.YP, angle * 2);
            return;
        }
        view.spin(spindle, 0, 0, 0, Axis.XP, angle);
        view.spin(stone, 0, 4.68F, 0, Axis.YP, angle * 2);
        float offset = 0;
        if (state.processing) {
            offset = 0.47F * (float) Math.sin(Math.toRadians(angle * 6));
        }
        view.draw(grain, 0, -3.92F + offset, -7.1F);
    }

    /** 连接磨坊模型与机身 */
    public static void register() {
        bind(StoneMill.ID, MillRenderer::new);
    }
}
