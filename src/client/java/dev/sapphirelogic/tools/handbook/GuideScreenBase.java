package dev.sapphirelogic.tools.handbook;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** 让不同年代的原版界面共用同一套翻页和场景操作 */
abstract class GuideScreenBase extends Screen {
    /** 手册使用与物品同名的屏幕标题 */
    GuideScreenBase() {
        super(Component.translatable("item.sapphirelogic.handbook"));
    }

    /** 每帧使用游戏的部分刻，避免模型按整刻跳动 */
    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        float partial = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true);
        paint(new BookCanvas(graphics, font), graphics.mouseX(), graphics.mouseY(), partial);
    }

    /** 只在手册接收了操作后拦截鼠标 */
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
        if (click(event.x(), event.y(), event.button())) {
            return true;
        }
        return super.mouseClicked(event, twice);
    }

    /** 拖动展示台时改变观察角度 */
    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        return drag(event.x(), event.y(), event.button(), dx, dy);
    }

    /** 在物品索引上滚动时切换分组，在正文上滚动时翻页 */
    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        return scroll(x, vertical);
    }

    /** 未用到的按键交还给原版，包括退出时的 Esc */
    @Override
    public boolean keyPressed(KeyEvent event) {
        return key(event.key()) || super.keyPressed(event);
    }

    /** 只负责当前书页，不创建服务端菜单 */
    abstract void paint(BookCanvas canvas, int mouseX, int mouseY, float partial);

    /** 鼠标点击时返回操作是否已处理 */
    abstract boolean click(double x, double y, int button);

    /** 指针移动时旋转局部模型 */
    abstract boolean drag(double x, double y, int button, double dx, double dy);

    /** 滚轮翻动对应的书页 */
    abstract boolean scroll(double x, double delta);

    /** 处理本书支持的快捷键 */
    abstract boolean key(int code);
}
