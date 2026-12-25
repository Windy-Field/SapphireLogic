package dev.sapphirelogic.tools.legacy;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** 在没有新版按钮构造器时保存位置和悬停提示 */
public final class ButtonBuilder implements Button.OnTooltip {
    private final Component label;
    private final Button.OnPress action;
    private Component help;
    private int x;
    private int y;
    private int width;
    private int height;

    /** 按钮文字和点击操作仍由具体页面决定 */
    public ButtonBuilder(Component label, Button.OnPress action) {
        this.label = label;
        this.action = action;
    }

    /** 记录相对于游戏窗口的坐标 */
    public void bounds(int x, int y, int width, int height) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }

    /** 保存当前按钮的用途 */
    public void tooltip(Component help) {
        this.help = help;
    }

    /** 创建可使用鼠标和键盘的原版按钮 */
    public Button build() {
        return new Button(x, y, width, height, label, action, this);
    }

    /** 按需显示说明 */
    @Override
    public void onTooltip(Button button, PoseStack pose, int mouseX, int mouseY) {
        Screen screen = Minecraft.getInstance().screen;
        if (screen != null && help != null) {
            screen.renderTooltip(pose, help, mouseX, mouseY);
        }
    }
}
