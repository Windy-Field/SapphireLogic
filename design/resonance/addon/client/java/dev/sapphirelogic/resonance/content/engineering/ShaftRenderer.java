package dev.sapphirelogic.resonance.content.engineering;

import com.mojang.math.Axis;
import dev.sapphirelogic.resonance.tools.engineering.Foundry;
import dev.sapphirelogic.resonance.tools.engineering.MachineRenderer;
import dev.sapphirelogic.resonance.tools.engineering.MechanismState;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

/** 轴承固定，只有中间的木轴和两枚铜套转动 */
public final class ShaftRenderer extends MachineRenderer {
    private final ModelPart distant = Foundry.bake(Foundry.shaft(false));
    private final ModelPart shaft = Foundry.axle();

    /** 使用通用的运动采样和方块光照 */
    private ShaftRenderer(BlockEntityRendererProvider.Context context) {
    }

    /** 与水轮使用同一个世界轴方向 */
    @Override
    protected void draw(Foundry view, MechanismState state) {
        ModelPart active = shaft;
        if (state.pixelSize < DETAIL_SIZE) {
            active = distant;
        }
        view.spin(active, 0, 0, 0, Axis.ZP, axisAngle(state));
    }

    /** 绑定轴杆渲染器 */
    public static void register() {
        bind(DriveShaft.ID, ShaftRenderer::new);
    }
}
