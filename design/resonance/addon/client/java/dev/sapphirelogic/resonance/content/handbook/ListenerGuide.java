package dev.sapphirelogic.resonance.content.handbook;

import dev.sapphirelogic.resonance.content.creature.Listener;
import dev.sapphirelogic.resonance.content.creature.ListenerView;
import dev.sapphirelogic.resonance.tools.combat.Clockwork.Phase;
import dev.sapphirelogic.resonance.tools.combat.StationSignal;
import dev.sapphirelogic.tools.handbook.Demo;
import dev.sapphirelogic.tools.handbook.Scene;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.block.Blocks;

/** 手册用游戏里的同一只机体演示三种呼号、开甲窗口和求救节奏，不在场景里生成生物 */
final class ListenerGuide {
    static final int STEPS = 6;
    static final int DURATION = StationSignal.SOS.cycle();

    /** 同步显示机身灯带与脚下的八格样板，第四步露出核心 */
    static void show(Demo demo) {
        Scene scene = demo.scene;
        scene.view(16, 12, 3.5F);
        scene.angle(0, 18);
        ListenerView.Pose pose = new ListenerView.Pose();
        pose.pose = Pose.STANDING;
        pose.scale = Listener.SCALE;
        pose.ageScale = 1;
        pose.bodyRot = -18;
        pose.ageInTicks = demo.time;
        pose.age = demo.age;
        pose.phase = Phase.CALL;
        pose.call = StationSignal.D;
        if (demo.step == 1) {
            pose.call = StationSignal.R;
        } else if (demo.step == 2) {
            pose.call = StationSignal.U;
        } else if (demo.step == 3) {
            pose.phase = Phase.OPEN;
        } else if (demo.step == 4) {
            pose.phase = Phase.DODGE;
            pose.recoil = demo.age % 40;
            pose.call = StationSignal.SILENT;
        } else if (demo.step == 5) {
            pose.phase = Phase.DISTRESS;
            pose.call = StationSignal.SOS;
        }
        new Specimen(scene, "listener", pose, 0, 0, 0);
        platform(scene, pose);
        demo.explain(demo.step + 1);
        for (int page = 0; page < STEPS; page = page + 1) {
            demo.jump(demo.label(page + 1), page);
        }
    }

    /** 把报台的静态灯号摆在机身前方，玩家可暂停对照孔位 */
    private static void platform(Scene scene, ListenerView.Pose pose) {
        for (int east = -4; east <= 4; east = east + 1) {
            for (int south = -2; south <= 5; south = south + 1) {
                scene.piece(east, -0.4F, south, 1, 0.4F, 1, Blocks.POLISHED_TUFF.defaultBlockState());
            }
        }
        if (pose.phase == Phase.CALL) {
            for (int bit = 0; bit < 8; bit = bit + 1) {
                scene.lamp(bit - 3.5F, 5, pose.call.lit(bit));
            }
        }
    }
}
