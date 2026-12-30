package dev.sapphirelogic.resonance.content.engineering;

import com.mojang.math.Axis;
import dev.sapphirelogic.resonance.tools.engineering.Foundry;
import dev.sapphirelogic.resonance.tools.engineering.MachineRenderer;
import dev.sapphirelogic.resonance.tools.engineering.MechanismState;
import dev.sapphirelogic.resonance.tools.engineering.MachineMesh;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

import static dev.sapphirelogic.resonance.tools.engineering.Foundry.*;

/** 楼层机头的蓝晶轴帽和双铜索轮会按升降方向正反转动 */
public final class LiftRenderer extends MachineRenderer {
    private final ModelPart spool;

    /** 中间是绳芯，两侧包铜，亮色缝线让转向更容易看清 */
    private LiftRenderer(BlockEntityRendererProvider.Context context) {
        MachineMesh part = new MachineMesh();
        part.box(LEATHER, -5, -1.8F, -1.8F, 10, 3.6F, 3.6F);
        for (int side : new int[]{-1, 1}) {
            part.side(side, COPPER, 3.5F, -2.3F, -2.3F, 1.3F, 4.6F, 4.6F);
            part.side(side, PATINA, 0.4F, -2.13F, -2.13F, 1.6F, 4.26F, 4.26F);
            part.side(side, BRASS, 0.52F, 2.13F, -1.14F, 1.36F, 0.42F, 2.2F);
        }
        spool = bake(part);
    }

    /** 机头与轿厢分开绘制，中间楼层不需要额外生成轴杆 */
    @Override
    protected void draw(Foundry view, MechanismState state) {
        view.spin(spool, 0, -0.5F, -5.12F, Axis.XP, state.degrees * 2);
    }

    /** 注册固定机头与移动平台 */
    public static void register() {
        bind(ResonanceLift.ID, LiftRenderer::new);
        CarRenderer.register();
    }
}
