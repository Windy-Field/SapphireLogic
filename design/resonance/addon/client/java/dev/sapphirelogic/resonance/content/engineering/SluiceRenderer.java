package dev.sapphirelogic.resonance.content.engineering;

import com.mojang.math.Axis;
import dev.sapphirelogic.resonance.tools.engineering.Foundry;
import dev.sapphirelogic.resonance.tools.engineering.MachineEntity;
import dev.sapphirelogic.resonance.tools.engineering.MachineMesh;
import dev.sapphirelogic.resonance.tools.engineering.MachineRenderer;
import dev.sapphirelogic.resonance.tools.engineering.MechanismState;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.phys.AABB;

import static dev.sapphirelogic.resonance.tools.engineering.Foundry.*;

/** 卷闸每升高一片就把顶片收进梁里，其余木板作为一个整体连续上移 */
public final class SluiceRenderer extends MachineRenderer {
    private static final int SLATS = 8;
    private static final int HEIGHT = 4;
    private static final int RISE = HEIGHT * SLATS;
    private static final int BOTTOM = -8 - RISE + HEIGHT / 2;
    private final ModelPart[] gates = new ModelPart[SLATS + 1];
    private final ModelPart[] distant = new ModelPart[SLATS + 1];
    private final ModelPart barrel;

    /** 八种露出高度提前烘焙，关闸时一次提交整扇门 */
    private SluiceRenderer(BlockEntityRendererProvider.Context context) {
        for (int count = 1; count <= SLATS; count = count + 1) {
            gates[count] = panels(count, true);
            distant[count] = panels(count, false);
        }
        MachineMesh shaft = new MachineMesh();
        shaft.box(SHADOW, -6.5F, -2.24F, -2.24F, 13, 4.48F, 4.48F);
        shaft.box(OAK, -6.3F, 2.15F, -1.53F, 12.6F, 0.49F, 3.06F);
        for (int x : new int[]{-6, -1, 4}) {
            shaft.box(COPPER, x, -2.52F, -2.52F, 2, 5.04F, 5.04F);
            shaft.box(BRASS, x + 0.28F, -0.66F, -2.8F, 1.44F, 1.32F, 0.48F);
        }
        barrel = bake(shaft);
    }

    /** 木板、浅色封边与底部铜条分段放置，消除交叠的薄片 */
    private static ModelPart panels(int count, boolean detail) {
        MachineMesh strip = new MachineMesh();
        for (int row = 0; row < count; row = row + 1) {
            float center = row * HEIGHT;
            for (int side : new int[]{-1, 1}) {
                float base = center - 1.94F;
                if (row == 0) {
                    strip.side(side, PATINA, 0, -2, -1.94F, 23.91F, 1.25F, 3.88F);
                    base = -0.75F;
                }
                float top = center + 1.94F;
                if (detail) {
                    top = top - 0.58F;
                    strip.side(side, OAK, 0, top, -1.73F, 23.91F, 0.58F, 3.46F);
                }
                strip.side(side, WALNUT, 0, base, -1.64F, 23.91F, top - base, 3.28F);
            }
            for (int column : new int[]{-21, 0, 21}) {
                strip.box(IRON, column - 1.2F, center - 1.95F, -2.13F, 2.4F, 3.9F, 4.26F);
                if (detail) {
                    strip.box(COPPER, column - 0.67F, center - 0.64F, -2.42F, 1.34F, 1.28F, 4.84F);
                }
            }
        }
        return bake(strip);
    }

    /** 读取与服务端相同的开度曲线，在两刻之间也能看到移动 */
    @Override
    protected float extension(MachineEntity machine, double now) {
        return ((GateUnit) machine).lift(now);
    }

    /** 卷筒和闸板共用一个开度，完全开启后不再提交闸板 */
    @Override
    protected void draw(Foundry view, MechanismState state) {
        float offset = state.glide * RISE;
        view.spin(barrel, 0, 0.5F, -6.25F, Axis.XP, state.glide * 540);
        int visible = SLATS - (int) (offset / HEIGHT);
        if (visible > 0) {
            ModelPart panel = gates[visible];
            if (state.pixelSize < DETAIL_SIZE) {
                panel = distant[visible];
            }
            view.draw(panel, 0, BOTTOM + offset, 0);
        }
    }

    /** 闸板覆盖三格宽和下方两格，镜头只看到闸底时仍然保留 */
    @Override
    protected AABB bounds(MachineEntity machine) {
        return super.bounds(machine).inflate(1, 0, 1).expandTowards(0, -2, 0);
    }

    /** 观察水道时控制器本身可能在画面上方 */
    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    /** 注册水闸活动零件 */
    public static void register() {
        bind(SluiceGate.ID, SluiceRenderer::new);
    }
}
