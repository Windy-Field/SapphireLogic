package dev.sapphirelogic.tools.handbook;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** 旧版屏幕直接接收画布和鼠标坐标，书页逻辑仍由同一套类处理 */
abstract class GuideScreenBase extends Screen {
    /** 使用物品注册时的语言键 */
    GuideScreenBase() {
        super(Component.translatable("item.sapphirelogic.handbook"));
    }

    /** 将旧版渲染参数交给共用的书页 */
    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        paint(new BookCanvas(graphics, font), mouseX, mouseY, partialTick);
    }

    /** 手册没有处理的点击仍交给游戏 */
    @Override
    public boolean mouseClicked(double x, double y, int button) {
        return click(x, y, button) || super.mouseClicked(x, y, button);
    }

    /** 拖动只改变预览角度 */
    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        return drag(x, y, button, dx, dy);
    }

    /** 翻动书页或物品索引 */
    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        return scroll(x, vertical);
    }

    /** 先处理手册快捷键，再交还原版的退出和读屏操作 */
    @Override
    public boolean keyPressed(int code, int scan, int modifiers) {
        return key(code) || super.keyPressed(code, scan, modifiers);
    }

    /** 绘制两页纸和小场景 */
    abstract void paint(BookCanvas canvas, int mouseX, int mouseY, float partial);

    /** 检查点击的目标 */
    abstract boolean click(double x, double y, int button);

    /** 拖动旋转模型 */
    abstract boolean drag(double x, double y, int button, double dx, double dy);

    /** 滚轮翻页 */
    abstract boolean scroll(double x, double delta);

    /** 方向键、空格和回车 */
    abstract boolean key(int code);
}
