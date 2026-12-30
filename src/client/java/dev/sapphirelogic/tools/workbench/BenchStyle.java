package dev.sapphirelogic.tools.workbench;

import dev.sapphirelogic.SapphireLogic;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** 公共面板的像素样式，文字使用玩家当前资源包的字体 */
final class BenchStyle {
    static final int PAD_X = 46;
    static final int PAD_Y = 42;
    static final int PAD_WIDTH = 108;
    static final int PAD_HEIGHT = 70;
    static final int ARROW_WIDTH = 16;
    static final int PREVIOUS_X = PAD_X;
    static final int NEXT_X = PAD_X + PAD_WIDTH - ARROW_WIDTH;
    static final int INK = 0xFF353338;
    private static final int DATA = 0xFF8CE6FF;
    private static final int CLOCK = 0xFFFFC35E;
    private static final int RESET = 0xFFFF9685;
    private static final float PREVIEW_SCALE = 1.5F;
    static final int NOTE = 0xFFF4EDDA;
    static final int READY = 0xFF92E6B0;
    static final int MISSING = 0xFFFFB190;
    private static final Identifier PANEL = texture("workbench");

    /** 模组的工作台贴图都放在同一个资源目录 */
    static Identifier texture(String name) {
        return Identifier.fromNamespaceAndPath(SapphireLogic.MOD_ID, "textures/gui/workbench/" + name + ".png");
    }

    /** 将一张完整像素贴图画在指定位置，不改变原来的像素比例 */
    static void sprite(GuiGraphicsExtractor graphics, Identifier texture, int left, int top, int width, int height) {
        graphics.blit(texture, left, top, left + width, top + height, 0, 1, 0, 1);
    }

    /** 绘制背景、真实材料槽和背包的槽位边框 */
    static void drawPanel(GuiGraphicsExtractor graphics, WorkbenchMenu menu, int left, int top) {
        sprite(graphics, PANEL, left, top, BenchLayout.WIDTH, BenchLayout.HEIGHT);
        for (int index = 0; index < menu.inputCount(); index = index + 1) {
            int y = top + BenchLayout.inputY(index, menu.inputCount());
            int x = left + BenchLayout.INPUT_X;
            graphics.fill(x - 2, y - 2, x + 18, y + 18, 0xFF424242);
            graphics.fill(x - 1, y - 1, x + 18, y + 18, 0xFFFFFFFF);
            graphics.fill(x - 1, y - 1, x + 17, y + 17, 0xFF888888);
            if (!menu.getSlot(index).hasItem()) {
                graphics.fakeItem(menu.cost(index), x, y);
                graphics.fill(x, y, x + 16, y + 16, 0x99888888);
            }
        }
        int output = menu.inputCount();
        if (!menu.getSlot(output).hasItem()) {
            // 未装配时放大图样，成品入槽后改用原版槽位的正常大小
            graphics.pose().pushMatrix();
            graphics.pose().translate(left + BenchLayout.RESULT_X - 4, top + BenchLayout.RESULT_Y - 4);
            graphics.pose().scale(PREVIEW_SCALE, PREVIEW_SCALE);
            graphics.fakeItem(menu.preview(), 0, 0);
            graphics.pose().popMatrix();
        } else {
            graphics.outline(left + BenchLayout.RESULT_X - 5, top + BenchLayout.RESULT_Y - 5, 26, 26, READY);
        }
    }

    /** 按实际字宽居中，较长的资源包翻译会缩小到可用宽度 */
    static void label(GuiGraphicsExtractor graphics, Font font, Component text, int center, int top,
                      int width, int color) {
        int length = font.width(text);
        float scale = 1.0F;
        if (length > width) {
            scale = (float) width / length;
        }
        graphics.pose().pushMatrix();
        graphics.pose().translate(center, top + font.lineHeight / 2.0F);
        graphics.pose().scale(scale, scale);
        graphics.text(font, text, -length / 2, -font.lineHeight / 2, color, false);
        graphics.pose().popMatrix();
    }

    /** 放大图只保留面板外框和背包，左右两级的门和反馈线用整块工作区显示 */
    static void drawDiagram(GuiGraphicsExtractor graphics, Font font, WorkbenchPlan plan, int left, int top) {
        sprite(graphics, PANEL, left, top, BenchLayout.WIDTH, BenchLayout.HEIGHT);
        int origin = left + 6;
        int upper = top + 27;
        sprite(graphics, texture(plan.diagram + "_logic"), origin, upper, 200, 88);
        String key = "sapphirelogic.bench." + plan.result;
        label(graphics, font, Component.translatable(key + ".master"), origin + 56, upper + 5, 82, NOTE);
        label(graphics, font, Component.translatable(key + ".slave"), origin + 143, upper + 5, 82, NOTE);
        label(graphics, font, Component.literal("D"), origin + 8, upper + 21, 8, DATA);
        label(graphics, font, Component.literal("Q"), origin + 192, upper + 24, 8, DATA);
        label(graphics, font, Component.literal("CLK"), origin + 22, upper + 76, 20, CLOCK);
        label(graphics, font, Component.translatable(key + ".hint"), origin + 109, upper + 76, 145, RESET);
    }

    /** 端口图与实物同向，金色代表时钟，珊瑚色代表复位 */
    private static void drawPins(GuiGraphicsExtractor graphics, Font font, String name, int left, int top) {
        sprite(graphics, texture(name), left + 2, top + 2, PAD_WIDTH - 4, PAD_HEIGHT - 4);
        label(graphics, font, Component.literal("Q"), left + 54, top + 3, 12, DATA);
        label(graphics, font, Component.literal("D"), left + 54, top + 59, 12, DATA);
        label(graphics, font, Component.literal("CLK"), left + 15, top + 30, 21, CLOCK);
        label(graphics, font, Component.literal("RST"), left + 93, top + 30, 21, RESET);
    }

    /** 按成品 ID 读取说明，新增装配页无需修改绘图代码 */
    static void drawDevice(GuiGraphicsExtractor graphics, Font font, WorkbenchMenu menu, int left, int top) {
        if (menu.plan().diagram != null) {
            drawPins(graphics, font, menu.plan().diagram, left, top);
            return;
        }
        String key = "sapphirelogic.bench." + menu.plan().result;
        Component description = Component.translatable(key);
        Component hint = Component.translatable(key + ".hint");
        graphics.pose().pushMatrix();
        graphics.pose().translate(left + 38, top + 5);
        graphics.pose().scale(2.0F, 2.0F);
        graphics.fakeItem(menu.preview(), 0, 0);
        graphics.pose().popMatrix();
        label(graphics, font, description, left + 54, top + 40, 100, NOTE);
        label(graphics, font, hint, left + 54, top + 54, 100, READY);
    }

    /** 在预览区展示每个槽位所需的数量，绿色表示材料已备齐 */
    static void drawCosts(GuiGraphicsExtractor graphics, Font font, WorkbenchMenu menu, int left, int top) {
        for (int index = 0; index < menu.inputCount(); index = index + 1) {
            int row = top + BenchLayout.inputY(index, menu.inputCount());
            ItemStack cost = menu.cost(index);
            int color = MISSING;
            if (menu.hasMaterial(index)) {
                color = READY;
            }
            int supplied = menu.getSlot(index).getItem().getCount();
            Component count = Component.literal(supplied + "/" + cost.getCount());
            label(graphics, font, cost.getHoverName(), left + 83, row + 4, 65, NOTE);
            label(graphics, font, count, left + 135, row + 4, 32, color);
        }
    }
}
