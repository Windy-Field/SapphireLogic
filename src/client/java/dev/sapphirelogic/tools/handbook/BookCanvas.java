package dev.sapphirelogic.tools.handbook;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

/** 将手册上的逻辑坐标换算成当前窗口的界面坐标 */
final class BookCanvas {
    private final GuiGraphicsExtractor graphics;
    final Font font;
    private int originX;
    private int originY;
    private float zoom;

    /** 只借用当帧的画布和玩家正在使用的字体 */
    BookCanvas(GuiGraphicsExtractor graphics, Font font) {
        this.graphics = graphics;
        this.font = font;
    }

    /** 缩小窗口时让两页一起缩放，点击也使用这个比例 */
    void begin(int left, int top, float scale) {
        originX = left;
        originY = top;
        zoom = scale;
        graphics.pose().pushMatrix();
        graphics.pose().translate(left, top);
        graphics.pose().scale(scale, scale);
    }

    /** 归还调用方的绘制坐标 */
    void end() {
        graphics.pose().popMatrix();
    }

    /** 以矩形的起点和宽高绘制色块 */
    void rect(int x, int y, int width, int height, int color) {
        if (width > 0 && height > 0) {
            graphics.fill(x, y, x + width, y + height, color);
        }
    }

    /** 窄按钮优先保留完整译名，只在确实放不下时缩小字体 */
    void text(String value, int x, int y, int width, int color) {
        int length = font.width(value);
        if (length <= width) {
            graphics.text(font, value, x, y, color, false);
            return;
        }
        float scale = (float) width / length;
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y + (1 - scale) * 4);
        graphics.pose().scale(scale, scale);
        graphics.text(font, value, 0, 0, color, false);
        graphics.pose().popMatrix();
    }

    /** 在给定区域内水平居中 */
    void center(String value, int x, int y, int width, int color) {
        int padding = Math.max(0, width - font.width(value)) / 2;
        text(value, x + padding, y, width, color);
    }

    /** 图标使用当前资源包的真实物品模型 */
    void icon(ItemStack stack, int x, int y) {
        graphics.fakeItem(stack, x, y);
    }

    /** 先定位书签的图标中心，再把物品的可见轮廓移到这里 */
    void bookmark(BookIcon item, int centerX, int centerY) {
        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(centerX, centerY);
        pose.scale(item.scale, item.scale);
        pose.translate(item.offsetX, item.offsetY);
        icon(item.stack, -BookIcon.HALF, -BookIcon.HALF);
        pose.popMatrix();
    }

    /** 让游戏为三维场景分配独立的画中画区域 */
    void world(Scene scene, int x, int y, int width, int height) {
        int left = originX + Math.round(zoom * x);
        int top = originY + Math.round(zoom * y);
        int right = originX + Math.round(zoom * (x + width));
        int bottom = originY + Math.round(zoom * (y + height));
        float scale = Math.min((right - left) / scene.span, (bottom - top) / scene.rise);
        var view = new ScenePainter.View(scene, left, top, right, bottom, scale);
        graphics.guiRenderState.addPicturesInPictureState(view);
    }
}
