package dev.sapphirelogic.resonance.content.engineering;

import com.mojang.math.Axis;
import dev.sapphirelogic.resonance.content.power.SapphireMotor;
import dev.sapphirelogic.resonance.tools.engineering.Foundry;
import dev.sapphirelogic.resonance.tools.engineering.PowerRenderer;
import dev.sapphirelogic.resonance.tools.engineering.MachineMesh;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

import static dev.sapphirelogic.resonance.tools.engineering.Foundry.*;

/** 六片青铜散热翼和转动的铜轴帽让电动机与四极发电机分开辨认 */
public final class MotorRenderer extends PowerRenderer {
    private final ModelPart fan;
    private final ModelPart hub;

    /** 散热翼交错使用氧化铜与黄铜，轴帽嵌一条蓝晶 */
    private MotorRenderer(BlockEntityRendererProvider.Context context) {
        super(6, PATINA);
        MachineMesh vane = new MachineMesh();
        vane.box(SEA, -0.65F, 1.4F, 0, 1.36F, 3.23F, 0.72F);
        vane.box(PATINA, -1.26F, 2.29F, -0.21F, 1.97F, 1.88F, 0.86F);
        vane.box(BRASS, -1.22F, 2.3F, -0.37F, 0.64F, 1.76F, 0.26F);
        fan = ring(6, new MachineMesh[]{vane});
        MachineMesh cap = new MachineMesh();
        cap.box(COPPER, -1.95F, -1.95F, -0.45F, 3.9F, 3.9F, 1.2F);
        cap.box(BRASS, -1.42F, -1.42F, -0.64F, 2.84F, 2.84F, 0.32F);
        cap.box(GLASS, -0.65F, -1.2F, -0.83F, 1.3F, 2.4F, 0.39F);
        hub = bake(cap);
    }

    /** 电流驱动同一只转子，角度直接使用轴的连续相位 */
    @Override
    protected void rotor(Foundry view, float angle, int load) {
        view.spin(fan, 0, 0.5F, -6.86F, Axis.ZP, angle * ratio());
        view.lit(Math.min(load, 15)).spin(hub, 0, 0.5F, -7.26F, Axis.ZP, angle * ratio());
    }

    /** 近距和远距模型共享一个变速比 */
    @Override
    protected int ratio() {
        return -3;
    }

    /** 注册客户端的电动机外观 */
    public static void register() {
        bind(SapphireMotor.ID, MotorRenderer::new);
    }
}
