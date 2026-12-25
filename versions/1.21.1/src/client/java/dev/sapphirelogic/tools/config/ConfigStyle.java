package dev.sapphirelogic.tools.config;

import dev.sapphirelogic.SapphireLogic;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** 配置页的颜色、间距和背景绘制，按钮行为由 ConfigScreen 处理 */
final class ConfigStyle {
    static final int WIDTH = 304;
    static final int ROW_HEIGHT = 32;
    static final int ROWS = 4;
    static final int TOP = 44;
    static final int FOOTER = TOP + ROWS * ROW_HEIGHT + 10;
    static final int HEIGHT = FOOTER + 32;
    static final int INSET = 12;
    static final int SWITCH_WIDTH = 66;
    static final int SWITCH_X = WIDTH - INSET - SWITCH_WIDTH;
    static final int ERROR = 0xFFFF9999;
    private static final int TEXT = 0xFFF7F2E9;
    private static final int NOTE = 0xFFB2BED0;
    private static final int ACCENT = 0xFF49BCFF;
    private static final ResourceLocation SAPPHIRE =
            ResourceLocation.fromNamespaceAndPath(SapphireLogic.MOD_ID, "textures/item/sapphire.png");

    /** 画出蓝宝石标题和面板，坐标均相对于面板左上角 */
    static void panel(GuiGraphics graphics, Font font, int left, int top, Component title) {
        int right = left + WIDTH;
        graphics.fill(left + 2, top + 3, right + 2, top + HEIGHT + 3, 0x80000000);
        graphics.fill(left, top, right, top + HEIGHT, 0xF2151B25);
        graphics.renderOutline(left, top, WIDTH, HEIGHT, 0xFF536077);
        graphics.fill(left + 1, top + 1, right - 1, top + 3, ACCENT);
        graphics.blit(SAPPHIRE, left + INSET, top + 10, 0, 0, 22, 22, 22, 22);
        graphics.drawString(font, title, left + 41, top + 10, TEXT);
        Component subtitle = Component.translatable("sapphirelogic.config.subtitle");
        graphics.drawString(font, subtitle, left + 41, top + 24, NOTE, false);
        graphics.fill(left + INSET, top + FOOTER - 6, right - INSET, top + FOOTER - 5, 0xFF3B4556);
    }

    /** 每个选项显示名称、简短说明和启用标记 */
    static void row(GuiGraphics graphics, Font font, int left, int top, String key, boolean enabled) {
        int marker = 0xFF596476;
        if (enabled) {
            marker = 0xFF75D8B0;
        }
        graphics.fill(left + 7, top, left + WIDTH - 7, top + ROW_HEIGHT - 2, 0xFF212B3B);
        graphics.fill(left + INSET, top + 5, left + INSET + 2, top + 25, marker);
        int textX = left + INSET + 8;
        Component name = Component.translatable("sapphirelogic.config." + key);
        Component hint = Component.translatable("sapphirelogic.config." + key + ".hint");
        graphics.drawString(font, name, textX, top + 4, TEXT);
        String shortened = font.plainSubstrByWidth(hint.getString(), SWITCH_X - INSET - 14);
        graphics.drawString(font, shortened, textX, top + 17, NOTE, false);
    }
}
