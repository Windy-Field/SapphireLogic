package dev.sapphirelogic.resonance.check;

import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelTerrainRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.network.chat.Component;

import java.util.Locale;
import java.util.function.Consumer;

/** 可选的实机拍摄工具。保留每帧实际的世界时间，剪辑时能按原速回放 */
final class TourRecorder implements LevelRenderEvents.AfterRenderPass, Consumer<Component> {
    private static final int FRACTIONS = 1000;
    private static final int SHORTEST_INTERVAL = 320;
    private final String name;
    private volatile int scene;
    private long captured = -1;

    /** 每个测试计划使用自己的前缀，隔离客户端之外不会安装这个回调 */
    TourRecorder(String name) {
        this.name = name;
    }

    /** 机位移动和区块加载期间传入零，只录制稳定画面 */
    void select(int clip) {
        scene = clip;
    }

    /** 渲染完不透明和透明物体后保存真实游戏帧，不按客户端游戏刻重复截屏 */
    @Override
    public void afterRenderPass(LevelTerrainRenderContext context) {
        int clip = scene;
        if (clip == 0) {
            return;
        }
        Minecraft game = Minecraft.getInstance();
        if (game.level == null || game.player == null) {
            return;
        }
        double partial = game.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        long stamp = Math.round((game.level.getGameTime() + partial) * FRACTIONS);
        if (stamp - captured < SHORTEST_INTERVAL) {
            return;
        }
        captured = stamp;
        String file = String.format(Locale.ROOT, "%sClip%02d_%010d.png", name, clip, stamp);
        Screenshot.grab(game.gameDirectory, file, game.gameRenderer.mainRenderTarget(), 1, this);
    }

    /** 截图失败时保留原因，避免几百条成功记录盖住试验报告 */
    @Override
    public void accept(Component message) {
        if (!message.getString().contains(name + "Clip")) {
            System.out.println("COURT FILM " + message.getString());
        }
    }
}
