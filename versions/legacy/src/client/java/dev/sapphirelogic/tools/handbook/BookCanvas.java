package dev.sapphirelogic.tools.handbook;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;

/** 将手册上的逻辑坐标换算成当前窗口的界面坐标 */
final class BookCanvas {
    private final GuiGraphics graphics;
    final Font font;

    /** 只借用当帧的画布和玩家正在使用的字体 */
    BookCanvas(GuiGraphics graphics, Font font) {
        this.graphics = graphics;
        this.font = font;
    }

    /** 缩小窗口时让两页一起缩放，点击也使用这个比例 */
    void begin(int left, int top, float scale) {
        graphics.pose().pushPose();
        graphics.pose().translate(left, top, 0);
        graphics.pose().scale(scale, scale, 1);
    }

    /** 归还调用方的绘制坐标 */
    void end() {
        graphics.pose().popPose();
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
            graphics.drawString(font, value, x, y, color, false);
            return;
        }
        float scale = (float) width / length;
        graphics.pose().pushPose();
        graphics.pose().translate(x, y + (1 - scale) * 4, 0);
        graphics.pose().scale(scale, scale, 1);
        graphics.drawString(font, value, 0, 0, color, false);
        graphics.pose().popPose();
    }

    /** 在给定区域内水平居中 */
    void center(String value, int x, int y, int width, int color) {
        int padding = Math.max(0, width - font.width(value)) / 2;
        text(value, x + padding, y, width, color);
    }

    /** 图标使用当前资源包的真实物品模型 */
    void icon(ItemStack stack, int x, int y) {
        graphics.renderFakeItem(stack, x, y);
    }

    /** 旧版矩阵带深度，缩放图标时保持原来的深度 */
    void bookmark(BookIcon item, int centerX, int centerY) {
        var pose = graphics.pose();
        pose.pushPose();
        pose.translate(centerX, centerY, 0);
        pose.scale(item.scale, item.scale, 1);
        pose.translate(item.offsetX, item.offsetY, 0);
        icon(item.stack, -BookIcon.HALF, -BookIcon.HALF);
        pose.popPose();
    }

    /** 在书页局部坐标中居中绘制独立模型 */
    void world(Scene scene, int x, int y, int width, int height) {
        float scale = Math.min(width / scene.span, height / scene.rise);
        var renderer = new ScenePainter(graphics.pose(), scene);
        renderer.render(x + width / 2.0F, y + height / 2.0F, scale);
    }
}
