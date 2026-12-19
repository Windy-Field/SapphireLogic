package dev.sapphirelogic.tools.workbench;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** 工作台共用外框、材料清单、装配按钮和库存，具体设备只绘制中央工作区 */
public abstract class WorkbenchScreen extends AbstractContainerScreen<WorkbenchMenu> {
    private static final Component MATERIALS = Component.translatable("sapphirelogic.bench.materials");
    private static final Component RESULT = Component.translatable("sapphirelogic.bench.result");
    private static final Component COSTS = Component.translatable("sapphirelogic.bench.costs");
    private static final Component ASSEMBLE = Component.translatable("sapphirelogic.bench.assemble");
    private static final Component HINT = Component.translatable("sapphirelogic.bench.hint");
    private static final Component PREVIEW_HINT = Component.translatable("sapphirelogic.bench.preview_hint");
    private static final ItemStack BOOK = new ItemStack(Items.BOOK);
    private final Component previewTitle;
    private final ItemStack icon;
    private Button assemble;
    private boolean showCosts;

    /** 标题图标和预览区标题由每种设备自己选择 */
    protected WorkbenchScreen(WorkbenchMenu menu, Inventory inventory, Component title,
                              ItemStack icon, Component previewTitle) {
        super(menu, inventory, title, BenchLayout.WIDTH, BenchLayout.HEIGHT);
        this.icon = icon;
        this.previewTitle = previewTitle;
        inventoryLabelX = BenchLayout.INVENTORY_X - 1;
        inventoryLabelY = 118;
    }

    /** 在深色工作区创建设备专用的交互控件 */
    protected abstract void addPreviewControls(int left, int top);

    /** 根据当前设备的状态绘制预览，坐标从深色工作区左上角开始 */
    protected abstract void drawPreview(GuiGraphicsExtractor graphics, int left, int top);

    /** 原版先创建槽位，之后追加可用键盘操作的按钮 */
    @Override
    protected void init() {
        super.init();
        addRenderableWidget(new BookButton(leftPos + 182, topPos + 5));
        Button.Builder<?> builder = Button.builder(ASSEMBLE, new Assemble());
        builder.bounds(leftPos + 161, topPos + 91, 44, 19);
        assemble = addRenderableWidget(builder.build());
        assemble.active = menu.canAssemble();
        if (!showCosts) {
            addPreviewControls(leftPos + BenchStyle.PAD_X, topPos + BenchStyle.PAD_Y);
        }
    }

    /** 仅在客户端根据同步过来的槽位状态更新按钮 */
    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        assemble.active = menu.canAssemble();
        super.extractRenderState(graphics);
        // 空槽里的图案是放料提示，鼠标悬停时告诉玩家缺少什么
        for (int index = 0; index <= menu.inputCount(); index = index + 1) {
            Slot slot = menu.getSlot(index);
            if (slot.hasItem() || !isHovering(slot.x, slot.y, 16, 16, graphics.mouseX(), graphics.mouseY())) {
                continue;
            }
            Component hint = PREVIEW_HINT;
            if (index < menu.inputCount()) {
                ItemStack cost = menu.cost(index);
                hint = Component.translatable("sapphirelogic.bench.need", cost.getHoverName(), cost.getCount());
            }
            graphics.setTooltipForNextFrame(hint, graphics.mouseX(), graphics.mouseY());
        }
    }

    /** 用原版背景模糊和玩家当前资源包绘制面板 */
    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        BenchStyle.drawPanel(graphics, menu, leftPos, topPos);
        graphics.fakeItem(icon, leftPos + 8, topPos + 6);
        if (showCosts) {
            BenchStyle.drawCosts(graphics, font, menu, leftPos, topPos);
        } else {
            drawPreview(graphics, leftPos + BenchStyle.PAD_X, topPos + BenchStyle.PAD_Y);
        }
    }

    /** 原版调用这个方法时已经把坐标原点移到了面板左上角 */
    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        graphics.text(font, title, 27, 10, BenchStyle.INK, false);
        graphics.text(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, BenchStyle.INK, false);
        BenchStyle.label(graphics, font, MATERIALS, 24, 29, 30, BenchStyle.INK);
        BenchStyle.label(graphics, font, RESULT, 183, 29, 39, BenchStyle.INK);
        BenchStyle.label(graphics, font, menu.preview().getHoverName(), 183, 76, 45, BenchStyle.INK);
        Component heading = previewTitle;
        if (showCosts) {
            heading = COSTS;
        }
        BenchStyle.label(graphics, font, heading, 100, 29, 102, BenchStyle.INK);
    }

    /** 书本按钮切换预览和材料清单，不改动任何物品 */
    private final class BookButton extends AbstractButton {
        /** 为图标按钮提供原版悬停提示 */
        private BookButton(int x, int y) {
            super(x, y, 22, 18, HINT);
            setTooltip(Tooltip.create(HINT));
        }

        /** 切换后重建控件，避免在清单页误触预览开关 */
        @Override
        public void onPress(InputWithModifiers input) {
            showCosts = !showCosts;
            rebuildWidgets();
        }

        /** 使用原版按钮和书本物品贴图 */
        @Override
        protected void extractContents(GuiGraphicsExtractor graphics) {
            extractDefaultSprite(graphics);
            graphics.fakeItem(BOOK, getX() + 3, getY() + 1);
        }

        /** 朗读按钮的用途 */
        @Override
        public void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }

    /** 客户端向服务器提交一次装配请求 */
    private final class Assemble implements Button.OnPress {
        /** 按钮不直接扣除物品，也不自己生成成品 */
        @Override
        public void onPress(Button button) {
            if (menu.canAssemble() && minecraft.gameMode != null) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, WorkbenchMenu.ASSEMBLE);
            }
        }
    }
}
