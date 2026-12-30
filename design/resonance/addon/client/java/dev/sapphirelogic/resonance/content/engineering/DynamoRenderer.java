package dev.sapphirelogic.resonance.content.engineering;

import com.mojang.math.Axis;
import dev.sapphirelogic.resonance.content.power.SapphireDynamo;
import dev.sapphirelogic.resonance.tools.engineering.Foundry;
import dev.sapphirelogic.resonance.tools.engineering.PowerRenderer;
import dev.sapphirelogic.resonance.tools.engineering.MachineMesh;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

import static dev.sapphirelogic.resonance.tools.engineering.Foundry.*;

/** 四组铜线圈围绕固定的切面晶芯转动，真正发电时晶芯才会变亮 */
public final class DynamoRenderer extends PowerRenderer {
    private final ModelPart windings;
    private final ModelPart dark;
    private final ModelPart charged;
    private final ModelPart peak;

    /** 同一套蓝宝石切面有待机、发电、满载三种色阶 */
    private DynamoRenderer(BlockEntityRendererProvider.Context context) {
        super(4, COPPER);
        MachineMesh coil = new MachineMesh();
        coil.box(IRON, -1.08F, 1.31F, -0.15F, 2.16F, 3.49F, 0.6F);
        coil.box(COPPER, -1.81F, 3.01F, -0.55F, 3.62F, 1.61F, 1.28F);
        for (float x : new float[]{-1.4F, -0.25F, 0.9F}) {
            coil.box(BRASS, x, 2.86F, -0.7F, 0.5F, 1.92F, 1.48F);
        }
        windings = ring(4, new MachineMesh[]{coil});
        dark = crystal(MIDNIGHT, SAPPHIRE, GLASS);
        charged = crystal(SAPPHIRE, GLASS, AQUA);
        peak = crystal(GLASS, AQUA, ICE);
    }

    /** 用四个倒角与单侧高光呼应蓝宝石的物品图标 */
    private static ModelPart crystal(int border, int body, int shine) {
        MachineMesh gem = new MachineMesh();
        gem.box(border, -1.82F, -2.61F, -0.48F, 3.64F, 5.22F, 1.21F);
        gem.box(border, -2.47F, -1.88F, -0.52F, 4.94F, 3.76F, 1.29F);
        gem.box(body, -1.69F, -1.81F, -0.74F, 3.38F, 3.62F, 0.65F);
        gem.box(shine, 0.09F, 0.87F, -0.84F, 1.4F, 0.77F, 0.18F);
        gem.box(shine, 0.93F, 0.02F, -0.84F, 0.56F, 0.85F, 0.18F);
        return bake(gem);
    }

    /** 线圈经两倍增速转动，晶芯不跟转，停转后也能看清剩余电量 */
    @Override
    protected void rotor(Foundry view, float angle, int load) {
        view.spin(windings, 0, 0.51F, -6.86F, Axis.ZP, angle * ratio());
        if (load > 8) {
            view.lit(15).draw(peak, 0, 0.51F, -7.31F);
        } else if (load > 0) {
            view.lit(11).draw(charged, 0, 0.51F, -7.31F);
        } else {
            view.draw(dark, 0, 0.51F, -7.31F);
        }
    }

    /** 近距和远距模型共享一个变速比 */
    @Override
    protected int ratio() {
        return 2;
    }

    /** 只有谐振界客户端需要机芯模型 */
    public static void register() {
        bind(SapphireDynamo.ID, DynamoRenderer::new);
    }
}
