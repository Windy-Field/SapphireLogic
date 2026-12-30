package dev.sapphirelogic.resonance.check;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** 只在隔离的录制客户端使用空白的游戏内界面，移动鼠标不会意外改变取景 */
final class CameraScreen extends Screen {
    /** 打开原版界面会释放鼠标并清除游戏角色的移动按键 */
    CameraScreen() {
        super(Component.literal("实机录制"));
    }

    /** 保持世界继续运行，水轮与水流照常更新 */
    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** 沿用游戏世界本身的画面 */
    @Override
    public boolean isInGameUi() {
        return true;
    }

    /** 录制画面不加遮罩或模糊背景 */
    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
    }
}
