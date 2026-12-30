package dev.sapphirelogic.resonance.content.engineering;

import com.mojang.math.Axis;
import dev.sapphirelogic.resonance.tools.engineering.Foundry;
import dev.sapphirelogic.resonance.tools.engineering.MachineBlock;
import dev.sapphirelogic.resonance.tools.engineering.MachineEntity;
import dev.sapphirelogic.resonance.tools.engineering.MachineMesh;
import dev.sapphirelogic.resonance.tools.engineering.MachineRenderer;
import dev.sapphirelogic.resonance.tools.engineering.MechanismState;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.phys.AABB;

import static dev.sapphirelogic.resonance.tools.engineering.Foundry.*;

/** 大水轮的轮箍由八条直边组成，铜包角固定在每对木梁的末端 */
public final class MillWheelRenderer extends MachineRenderer {
    private static final int BOARDS_PER_SIDE = 3;
    private static final float FINE_TRIM = 1.12F;
    private final ModelPart near = build(true);
    private final ModelPart far = build(false);
    private final ModelPart axle = axle();

    /** 创建一次轮子的两套几何体，近处可见铜帽与木纹 */
    private MillWheelRenderer(BlockEntityRendererProvider.Context context) {
    }

    /** 三块木板首尾平接成一条长边，每条边对应一只宽水斗 */
    private static ModelPart build(boolean detail) {
        var edge = new MachineMesh();
        var corner = new MachineMesh();
        for (int side : new int[]{-1, 1}) {
            float z = side * 15;
            if (detail) {
                edge.band(SHADOW, 71.7F, 73, z, 6);
                edge.band(WALNUT, 73, 77.65F, z, 6.84F);
                edge.band(OAK, 77.65F, 79.36F, z, 7.24F);
                edge.band(WALNUT, 79.36F, 82.25F, z, 6.84F);
            } else {
                edge.band(WALNUT, 71.7F, 82.25F, z, 6.84F);
            }
            edge.band(COPPER, 82.25F, 85.47F, z, 6.43F);
            spoke(corner, z, detail);
        }
        for (int z : new int[]{-18, 0}) {
            edge.box(WALNUT, -3.35F, 76.5F, z, 6.7F, 9.1F, 18);
            edge.box(OAK, -3.69F, 85.6F, z, 7.38F, 2.02F, 18);
        }
        return hub(detail).octagon(edge, corner, BOARDS_PER_SIDE);
    }

    /** 木梁在轮毂内起步，末端收进包角，铆钉与梁的端面错开 */
    private static void spoke(MachineMesh frame, float z, boolean detail) {
        for (int part = 0; part < 4; part = part + 1) {
            float base = 10 + part * 17.5F;
            if (detail) {
                frame.box(EDGE, -4.2F, base, z - 3.14F, 8.4F, 17.5F, 6.28F);
                frame.box(OAK, -2.65F, base + 0.04F, z - 3.61F, 5.3F, 17.42F, 7.22F);
            } else {
                frame.box(OAK, -4.2F, base, z - 3.44F, 8.4F, 17.5F, 6.88F);
            }
        }
        frame.box(PATINA, -6.2F, 76.9F, z - 4.1F, 12.4F, 15.55F, 8.2F);
        frame.box(BRASS, -2.55F, 82.2F, z - 4.7F, 5.1F, 5.1F, 9.4F);
    }

    /** 轮心的青铜盖完全遮住内部轴头，完整大轮无需再绘制隐藏的木轴 */
    private static MachineMesh hub(boolean detail) {
        MachineMesh hub = new MachineMesh();
        for (int sign : new int[]{-1, 1}) {
            float z = sign * 16;
            for (int x : new int[]{-14, 0}) {
                for (int y : new int[]{-14, 0}) {
                    hub.box(SHADOW, x, y, z - 3.8F, 14, 14, 7.6F);
                    if (detail) {
                        hub.box(COPPER, x * 0.84F, y * 0.84F, z - 4.3F, 11.76F, 11.76F, 8.6F);
                    }
                }
            }
            hub.box(SEA, -8.8F, -8.8F, z - 4.9F, 17.6F, 17.6F, 9.8F);
            hub.box(BRASS, -5, -5, z - 5.4F, 10, 10, 10.8F);
            hub.box(GLASS, -3, -3, z - 5.7F, 6, 6, 11.4F);
            hub.box(EDGE, -6, -6, sign * 6.25F - 6.25F, 12, 12, 12.5F);
        }
        return hub;
    }

    /** 完整大轮使用四比一转速，轮缘、铆钉和轮心始终同相 */
    @Override
    protected void draw(Foundry view, MechanismState state) {
        float phase = axisAngle(state);
        if (state.stage == MachineBlock.INCOMPLETE) {
            view.spin(axle, 0, 0, 0, Axis.ZP, phase);
            return;
        }
        ModelPart wheel = near;
        if (state.pixelSize < FINE_TRIM) {
            wheel = far;
        }
        view.spin(wheel, 0, 0, 0, Axis.ZP, phase / 4);
    }

    /** 从桥面或上下游仍可以看到大轮 */
    @Override
    public int getViewDistance() {
        return 144;
    }

    /** 检查完整大轮所占的十三格直径，沿轴线只占三格 */
    @Override
    protected AABB bounds(MachineEntity machine) {
        if (machine.front().getStepX() != 0) {
            return super.bounds(machine).inflate(1, 6, 6);
        }
        return super.bounds(machine).inflate(6, 6, 1);
    }

    /** 轮缘与轮心可能位于不同的渲染区段 */
    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    /** 绑定大轮独有的模型 */
    public static void register() {
        bind(MillWheel.LARGE_ID, MillWheelRenderer::new);
    }
}
