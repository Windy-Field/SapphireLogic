package dev.sapphirelogic.resonance.content.engineering;

import com.mojang.math.Axis;
import dev.sapphirelogic.resonance.tools.engineering.Foundry;
import dev.sapphirelogic.resonance.tools.engineering.MachineEntity;
import dev.sapphirelogic.resonance.tools.engineering.MachineMesh;
import dev.sapphirelogic.resonance.tools.engineering.MachineRenderer;
import dev.sapphirelogic.resonance.tools.engineering.MechanismState;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

/** 悬晶缓慢自转，收到正确波形时亮起一圈蓝白色光纹 */
public final class ResonatorRenderer extends MachineRenderer {
    private static final int TURN_TICKS = 160;
    private final ModelPart crystal;
    private final ModelPart halo;

    /** 在客户端加载模型时一次装好晶柱、切角和光环 */
    private ResonatorRenderer(BlockEntityRendererProvider.Context context) {
        MachineMesh gem = new MachineMesh();
        gem.box(Foundry.VIOLET, -2.25F, -2.35F, -2.25F, 4.5F, 4.7F, 4.5F);
        gem.box(Foundry.AMETHYST, -1.6F, -3.45F, -1.6F, 3.2F, 6.9F, 3.2F);
        gem.box(Foundry.LILAC, -0.8F, -4.25F, -0.8F, 1.6F, 8.5F, 1.6F);
        crystal = gemWithHighlights(gem);

        MachineMesh arc = new MachineMesh();
        arc.box(Foundry.AQUA, -0.67F, 4.42F, -0.16F, 1.34F, 0.34F, 0.32F);
        halo = new MachineMesh().wheel(16, new MachineMesh[]{arc});
    }

    /** 在晶柱的前后左右各加一块反光面 */
    private ModelPart gemWithHighlights(MachineMesh gem) {
        gem.box(Foundry.AMETHYST, -1.24F, -2.19F, -2.32F, 2.48F, 4.38F, 4.64F);
        gem.box(Foundry.LILAC, -1.2F, -1.8F, -2.38F, 0.63F, 3.3F, 4.76F);
        gem.box(Foundry.AMETHYST, -2.32F, -2.19F, -1.24F, 4.64F, 4.38F, 2.48F);
        gem.box(Foundry.LILAC, -2.38F, -1.8F, -1.2F, 4.76F, 3.3F, 0.63F);
        return Foundry.bake(gem);
    }

    /** 从客户端的游戏时间得到一圈内的相位，不修改服务器的计时 */
    @Override
    protected float extension(MachineEntity machine, double now) {
        return (float) (now % TURN_TICKS / TURN_TICKS);
    }

    /** 收到信号时提亮晶体，匹配成功后才显示光环 */
    @Override
    protected void draw(Foundry view, MechanismState state) {
        float angle = state.glide * 360;
        float height = 2.3F + 0.54F * (float) Math.sin(Math.toRadians(angle * 3));
        int light = 3;
        if (state.stage == ResonatorUnit.MATCHED) {
            light = 15;
            view.lit(light).spin(halo, 0, 2.3F, 2.6F, Axis.ZP, -angle);
        } else if (state.stage == ResonatorUnit.RECEIVING) {
            light = 8;
        }
        view.lit(light).spin(crystal, 0, height, 0, Axis.YP, angle);
    }

    /** 只为晶体谐振器注册悬晶模型 */
    public static void register() {
        bind(CrystalResonator.ID, ResonatorRenderer::new);
    }
}
