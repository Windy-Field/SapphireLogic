package dev.sapphirelogic.tools.legacy;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** 让使用矩阵栈的旧版界面也能共用装配台布局 */
public final class GuiGraphics {
    private final PoseStack pose;

    /** 每次绘制都使用游戏传入的当前坐标 */
    public GuiGraphics(PoseStack pose) {
        this.pose = pose;
    }

    /** 供预览图按比例缩放 */
    public PoseStack pose() {
        return pose;
    }

    /** 读取缩放后的屏幕宽度 */
    public int guiWidth() {
        return Minecraft.getInstance().getWindow().getGuiScaledWidth();
    }

    /** 读取缩放后的屏幕高度 */
    public int guiHeight() {
        return Minecraft.getInstance().getWindow().getGuiScaledHeight();
    }

    /** 绘制物品时保留界面原点 */
    public void renderFakeItem(ItemStack stack, int x, int y) {
        PreviewItem.draw(pose, stack, x, y);
    }

    /** 界面纹理全部使用完整图片 */
    public void blit(ResourceLocation image, int x, int y, int u, int v, int width, int height, int imageWidth, int imageHeight) {
        RenderSystem.setShaderTexture(0, image);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.enableBlend();
        GuiComponent.blit(pose, x, y, (float) u, (float) v, width, height, imageWidth, imageHeight);
        RenderSystem.disableBlend();
    }

    /** 填充矩形背景 */
    public void fill(int left, int top, int right, int bottom, int color) {
        GuiComponent.fill(pose, left, top, right, bottom, color);
    }

    /** 使用一像素线条描边 */
    public void renderOutline(int x, int y, int width, int height, int color) {
        fill(x, y, x + width, y + 1, color);
        fill(x, y + height - 1, x + width, y + height, color);
        fill(x, y, x + 1, y + height, color);
        fill(x + width - 1, y, x + width, y + height, color);
    }

    /** 居中显示错误提示 */
    public void drawCenteredString(Font font, Component message, int x, int y, int color) {
        GuiComponent.drawCenteredString(pose, font, message, x, y, color);
    }

    /** 默认绘制带阴影的标题 */
    public void drawString(Font font, Component text, int x, int y, int color) {
        drawString(font, text, x, y, color, true);
    }

    /** 保留玩家当前字体中的本地化文本 */
    public void drawString(Font font, Component text, int x, int y, int color, boolean shadow) {
        if (shadow) {
            font.drawShadow(pose, text, x, y, color);
        } else {
            font.draw(pose, text, x, y, color);
        }
    }

    /** 已按字宽截短的说明文字 */
    public void drawString(Font font, String text, int x, int y, int color, boolean shadow) {
        if (shadow) {
            font.drawShadow(pose, text, x, y, color);
        } else {
            font.draw(pose, text, x, y, color);
        }
    }
}
