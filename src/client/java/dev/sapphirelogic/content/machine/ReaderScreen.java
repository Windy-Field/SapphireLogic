package dev.sapphirelogic.content.machine;

import dev.sapphirelogic.tools.machine.ReaderPanel;
import dev.sapphirelogic.tools.machine.TapeCode;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** 纸带槽与八个打孔键。文字使用玩家的语言和原版字体 */
public final class ReaderScreen extends ReaderControls {
    /** 打开服务器同步的菜单 */
    public ReaderScreen(ReaderMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    /** 在客户端单独注册，服务器无需加载界面类 */
    public static void register() {
        MenuScreens.ScreenConstructor<ReaderMenu, ReaderScreen> screen = ReaderScreen::new;
        Registry.register(BuiltInClientRegistries.MENU_SCREEN, ReaderModule.READER, screen);
    }

    /** 先设置控件状态，再由原版绘制界面 */
    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        refreshButtons();
        super.extractRenderState(graphics);
        if (isHovering(ReaderMenu.PAPER_X, ReaderMenu.PAPER_Y, 16, 16, graphics.mouseX(), graphics.mouseY())) {
            if (!menu.loaded()) {
                Component hint = Component.translatable(PREFIX + "slot_hint");
                graphics.setTooltipForNextFrame(hint, graphics.mouseX(), graphics.mouseY());
            }
        }
    }

    /** 在物品和按钮下方绘制纸带及读头 */
    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        ReaderPanel.panel(graphics, menu, leftPos, topPos);
    }

    /** 只显示当前操作提示与读数，避免覆盖打孔区 */
    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        graphics.text(font, title, 9, 10, ReaderPanel.INK, false);
        graphics.text(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, ReaderPanel.INK, false);
        Component status = status();
        int right = ReaderPanel.WIDTH - 10 - font.width(status);
        graphics.text(font, status, right, 10, ReaderPanel.BLUE, false);
    }

    /** 根据拍号建立打孔键 */
    @Override
    protected AbstractButton newHole(int position) {
        return new HoleButton(position);
    }

    /** 带有焦点与朗读标签的单个打孔键 */
    private final class HoleButton extends AbstractButton {
        private final int position;

        /** 朗读时使用从一开始的拍号 */
        private HoleButton(int position) {
            super(leftPos + ReaderPanel.FIRST_HOLE + position * ReaderPanel.PITCH,
                    topPos + ReaderPanel.HOLE_TOP, 16, 20, Component.translatable(PREFIX + "hole", position + 1));
            this.position = position;
        }

        /** 请求翻转一位 */
        @Override
        public void onPress(InputWithModifiers input) {
            send(position);
        }

        /** 每帧从当前槽位重读，换带时不会显示旧程序 */
        @Override
        protected void extractContents(GuiGraphicsExtractor graphics) {
            boolean high = TapeCode.high(menu.code(), position);
            boolean highlight = active && (isHovered() || isFocused());
            ReaderPanel.hole(graphics, font, getX(), getY(), high, highlight);
        }

        /** 使用原版按钮的无障碍说明 */
        @Override
        public void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }
}
