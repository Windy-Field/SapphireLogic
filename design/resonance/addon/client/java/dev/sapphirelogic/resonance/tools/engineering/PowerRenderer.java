package dev.sapphirelogic.resonance.tools.engineering;

import com.mojang.math.Axis;

import dev.sapphirelogic.resonance.tools.power.PowerUnit;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.world.phys.Vec3;

import static dev.sapphirelogic.resonance.tools.engineering.Foundry.*;

/** 横轴带动面板上的转子，两侧晶体刻度表示储量，机芯颜色表示负载 */
public abstract class PowerRenderer extends MachineRenderer {
    private final ModelPart spindle;
    private static final int MARKS = 4;
    private final ModelPart[] gauges = new ModelPart[MARKS + 1];
    private final ModelPart coarse;
    private final ModelPart turning;

    /** 读数只属于机电设备，不向磨坊和水轮的模型添加状态 */
    private static final class Readout extends MechanismState {
        int charge;
        int load;
    }

    /** 左右两侧灯条用同一批方体绘制，保证外壳和刻度对称 */
    protected PowerRenderer(int blades, int edge) {
        MachineMesh shaft = new MachineMesh();
        shaft.box(OAK, -8.04F, -1.8F, -1.8F, 16.08F, 3.6F, 3.6F);
        spindle = bake(shaft);
        for (int step = 0; step <= MARKS; step = step + 1) {
            gauges[step] = marks(step);
        }
        coarse = distantRotor(blades, edge, SAPPHIRE);
        turning = distantRotor(blades, edge, AQUA);
    }

    /** 具体机型决定转子、晶体和亮度的表现 */
    protected abstract void rotor(Foundry view, float angle, int load);

    /** 为每台机器保留独立的电量指示 */
    @Override
    public MechanismState createRenderState() {
        return new Readout();
    }

    /** 在游戏线程取数，渲染线程不会访问容器 */
    @Override
    public void extractRenderState(MachineEntity machine, MechanismState state, float partialTicks,
                                   Vec3 camera, ModelFeatureRenderer.CrumblingOverlay cracks) {
        super.extractRenderState(machine, state, partialTicks, camera, cracks);
        var display = (Readout) state;
        var unit = (PowerUnit) machine;
        display.charge = unit.meter();
        display.load = unit.load();
    }

    /** 在同一根轴上按世界坐标保持转向，面板的四格刻度从下向上点亮 */
    @Override
    protected void draw(Foundry view, MechanismState state) {
        var display = (Readout) state;
        float spin = state.degrees;
        if (state.front.getClockWise().getAxisDirection().getStep() < 0) {
            spin = -spin;
        }
        if (state.pixelSize < DETAIL_SIZE) {
            drawDistant(view, spin, display.load);
            return;
        }
        view.spin(spindle, 0, 0, 0, Axis.XP, spin);
        rotor(view, spin, display.load);
        int bars = Math.ceilDiv(display.charge, MARKS);
        view.lit(12).draw(gauges[bars], 0, 0, -7.37F);
    }

    /** 远处合并小于一个像素的金属线，仍能通过晶芯的颜色判断是否在转换能量 */
    private void drawDistant(Foundry view, float angle, int load) {
        ModelPart part = coarse;
        if (load > 0) {
            part = turning;
        }
        view.spin(part, 0, 0.5F, -6.9F, Axis.ZP, angle * ratio());
    }

    /** 只保留一圈宽叶片和中心晶体，不单独提交每个铆钉 */
    private static ModelPart distantRotor(int blades, int edge, int core) {
        MachineMesh vane = new MachineMesh();
        vane.box(edge, -1.13F, 1.9F, -0.54F, 2.26F, 2.57F, 0.96F);
        MachineMesh plate = new MachineMesh();
        plate.box(core, -1.93F, -1.93F, -0.98F, 3.86F, 3.86F, 1.4F);
        return plate.wheel(blades, new MachineMesh[]{vane});
    }

    /** 同一机型的近景和远景共用转向与变速比 */
    protected abstract int ratio();

    /** 五种电量各自烘焙一次，所有发光窗只需提交一次 */
    private static ModelPart marks(int active) {
        MachineMesh bars = new MachineMesh();
        for (int step = 0; step < MARKS; step = step + 1) {
            float y = -3.6F + 2.28F * step;
            int color = MIDNIGHT;
            if (step < active) {
                color = AQUA;
            }
            for (int side : new int[]{-1, 1}) {
                bars.side(side, color, 4.72F, y, 0, 0.71F, 1.42F, 0.23F);
            }
        }
        return bake(bars);
    }
}
