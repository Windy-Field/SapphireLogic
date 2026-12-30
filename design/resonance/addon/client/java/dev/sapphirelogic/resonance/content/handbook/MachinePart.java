package dev.sapphirelogic.resonance.content.handbook;

import dev.sapphirelogic.resonance.tools.engineering.MachineBlock;
import dev.sapphirelogic.resonance.tools.engineering.MachineEntity;
import dev.sapphirelogic.resonance.tools.engineering.MechanismState;
import dev.sapphirelogic.resonance.tools.engineering.ProcessTable;
import dev.sapphirelogic.resonance.tools.engineering.ProcessingModule;
import dev.sapphirelogic.resonance.tools.engineering.RotaryMotion;
import dev.sapphirelogic.tools.workbench.WorkbenchMenu;
import dev.sapphirelogic.tools.handbook.Scene;
import dev.sapphirelogic.tools.handbook.ScenePainter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

import static dev.sapphirelogic.resonance.content.handbook.ResonanceGuide.ID;

/** 只模拟机件的运动，使用游戏里同一台机器的活动模型和材质 */
final class MachinePart implements Scene.Part {
    private final int x;
    private final int y;
    private final int z;
    private final BlockEntityRenderer<MachineEntity, MechanismState> renderer;
    private final MechanismState model;

    /** 给书页中的静止机壳配上真实的轮斗、转子或悬晶 */
    MachinePart(Scene scene, String name, int x, int y, int z, Direction front, int stage) {
        this.x = x;
        this.y = y;
        this.z = z;
        var state = Scene.state(ID + name);
        var machine = (MachineBlock) state.getBlock();
        state = state.setValue(MachineBlock.FRONT, front).setValue(MachineBlock.STAGE, stage);
        scene.block(x, y, z, state);
        var lookup = new MechanismState();
        lookup.blockEntityType = machine.type();
        renderer = Minecraft.getInstance().getBlockEntityRenderDispatcher().getRenderer(lookup);
        model = renderer.createRenderState();
        model.blockEntityType = machine.type();
        model.blockPos = new BlockPos(x, y, z);
        model.lightCoords = ScenePainter.LIGHT;
        model.front = front;
        model.stage = stage;
        model.pixelSize = 2;
        scene.add(this);
    }

    /** 同一条传动轴上的部件共用角度，大轮的传动比由其原有渲染器处理 */
    void spin(float degrees, boolean processing) {
        model.degrees = degrees;
        model.processing = processing;
    }

    /** 卷闸高度和晶体自转都用一段从零到一的运动表示 */
    void slide(float progress) {
        model.glide = progress;
    }

    /** 直接使用机型登记的配方，避免手册里另存一份时长和产量 */
    static ProcessTable.Step recipe(String machine, String tag) {
        for (var module : ProcessingModule.registered()) {
            if (!module.id.equals(machine)) {
                continue;
            }
            for (var step : module.steps()) {
                if (step.input().location().getPath().equals(tag)) {
                    return step;
                }
            }
        }
        throw new IllegalArgumentException("手册中找不到加工配方 " + machine + " " + tag);
    }

    /** 按玩家当前使用的语言读取材料名称 */
    static String itemName(String name) {
        return WorkbenchMenu.stack(name, 1).getHoverName().getString();
    }

    /** 直接复用原有的水轮加速和制动曲线 */
    static float angle(float time, boolean running) {
        var motion = new RotaryMotion();
        motion.turn(0, 1);
        if (!running) {
            motion.turn(24, 0);
            time = time + 24;
        }
        return (float) motion.degrees(time);
    }

    /** 原版方块实体渲染器约定的原点在方块西北下角 */
    @Override
    public void draw(ScenePainter painter) {
        var pose = painter.pose();
        pose.pushPose();
        pose.translate(x - 0.5F, y, z - 0.5F);
        renderer.submit(model, pose, painter.collector(), painter.camera());
        pose.popPose();
    }
}
