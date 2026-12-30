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

/** 小水轮的八条直边各装一只木斗，八个铜包角与辐条对齐 */
public final class WheelRenderer extends MachineRenderer {
    private static final int BOARDS_PER_SIDE = 1;
    private final ModelPart near = build(true);
    private final ModelPart far = build(false);
    private final ModelPart axle = axle();

    /** 加载资源时分别烘焙两种精细程度，运动时只在两者之间选择 */
    private WheelRenderer(BlockEntityRendererProvider.Context context) {
    }

    /** 轮轴、铜箍和蓝晶帽用不同深度，蓝晶帽不与轴端叠面 */
    private static ModelPart build(boolean detail) {
        MachineMesh hub = Foundry.shaft(detail);
        hub.box(SHADOW, -4.5F, -4.5F, -4.16F, 9, 9, 8.32F);
        if (detail) {
            hub.box(COPPER, -4, -4, -4.55F, 8, 8, 9.1F);
        }
        hub.box(PATINA, -3.5F, -3.5F, -4.85F, 7, 7, 9.7F);
        hub.box(GLASS, -1.5F, -1.5F, -8.18F, 3, 3, 16.36F);
        return hub.octagon(edge(detail), corner(detail), BOARDS_PER_SIDE);
    }

    /** 木斗装在直边中间，只露出一小截斗沿，保留平直的外轮廓 */
    private static MachineMesh edge(boolean detail) {
        MachineMesh frame = new MachineMesh();
        if (detail) {
            frame.box(WALNUT, -1.24F, 16.75F, -6.75F, 2.48F, 4.6F, 13.5F);
            frame.box(OAK, -1.4F, 21.35F, -6.93F, 2.8F, 0.85F, 13.86F);
        } else {
            frame.box(WALNUT, -1.36F, 16.75F, -6.75F, 2.72F, 5.45F, 13.5F);
        }
        for (int sign : new int[]{-1, 1}) {
            float depth = sign * 6.16F;
            if (detail) {
                frame.band(SHADOW, 16.55F, 17.32F, depth, 1.8F);
                frame.band(WALNUT, 17.32F, 19.85F, depth, 2.06F);
                frame.band(COPPER, 19.85F, 20.87F, depth, 2.33F);
            } else {
                frame.band(WALNUT, 16.55F, 20.87F, depth, 2.18F);
            }
        }
        return frame;
    }

    /** 辐条直达顶点，包角两面的方铆钉独立凸出 */
    private static MachineMesh corner(boolean detail) {
        MachineMesh part = new MachineMesh();
        part.box(OAK, -1.25F, 3.4F, -1.92F, 2.5F, 16.6F, 3.84F);
        part.box(WALNUT, -1.68F, 18.48F, -6.27F, 3.36F, 3.72F, 12.54F);
        if (detail) {
            part.box(WALNUT, -0.74F, 6.8F, -2.18F, 1.48F, 9.5F, 4.36F);
        }
        for (int sign : new int[]{-1, 1}) {
            float depth = sign * 6.16F;
            part.box(PATINA, -1.87F, 17.65F, depth - 1.31F, 3.74F, 5.02F, 2.62F);
            if (detail) {
                part.box(BRASS, -0.73F, 19.13F, depth - 1.57F, 1.46F, 1.69F, 3.14F);
            }
        }
        return part;
    }

    /** 净空不足时只留下轴承，两个精细程度使用同一转角 */
    @Override
    protected void draw(Foundry view, MechanismState state) {
        ModelPart wheel = near;
        if (state.stage == MachineBlock.INCOMPLETE) {
            wheel = axle;
        } else if (state.pixelSize < DETAIL_SIZE) {
            wheel = far;
        }
        view.spin(wheel, 0, 0, 0, Axis.ZP, axisAngle(state));
    }

    /** 轴心不在屏幕里时也检查整个轮面，不能在屏幕边缘突然消失 */
    @Override
    protected AABB bounds(MachineEntity machine) {
        if (machine.front().getStepX() != 0) {
            return super.bounds(machine).inflate(0.03, 1, 1);
        }
        return super.bounds(machine).inflate(1, 1, 0.03);
    }

    /** 小轮也会伸到相邻方块 */
    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    /** 注册水轮运动部件 */
    public static void register() {
        bind(WaterWheel.ID, WheelRenderer::new);
    }
}
