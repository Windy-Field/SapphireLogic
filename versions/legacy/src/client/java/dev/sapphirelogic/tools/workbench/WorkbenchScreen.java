package dev.sapphirelogic.tools.workbench;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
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
    private static final Component TABLE = Component.translatable("sapphirelogic.bench.table");
    private static final Component BACK = Component.translatable("sapphirelogic.bench.back");
    private static final int BOOK_X = 5;
    private static final int TABLE_X = 164;
    private static final int TABLE_WIDTH = 40;
    private static final ItemStack BOOK = new ItemStack(Items.BOOK);
    private final Component previewTitle;
    private final ItemStack icon;
    private Button assemble;
    private View view = View.PREVIEW;
    private int page;
    private int lastFill;

    /** 大图占用整个工作区，只有预览页可以拨动拉杆 */
    private enum View {
        PREVIEW, COSTS, TABLE, DIAGRAM
    }

    /** 标题图标和预览区标题由每种设备自己选择 */
    protected WorkbenchScreen(WorkbenchMenu menu, Inventory inventory, Component title,
                              ItemStack icon, Component previewTitle) {
        super(menu, inventory, title);
        imageWidth = BenchLayout.WIDTH;
        imageHeight = BenchLayout.HEIGHT;
        this.icon = icon;
        this.previewTitle = previewTitle;
        inventoryLabelX = BenchLayout.INVENTORY_X - 1;
        inventoryLabelY = 118;
    }

    /** 服务端确认补料后离开材料清单和真值表，让玩家看到当前成品 */
    protected boolean receivedFill() {
        if (menu.fillRevision() == lastFill) {
            return false;
        }
        lastFill = menu.fillRevision();
        view = View.PREVIEW;
        page = 0;
        return true;
    }

    /** 在深色工作区创建设备专用的交互控件 */
    protected abstract void addPreviewControls(int left, int top);

    /** 根据当前设备的状态绘制预览，坐标从深色工作区左上角开始 */
    protected abstract void drawPreview(GuiGraphics graphics, int left, int top);

    /** 原版先创建槽位，之后追加可用键盘操作的按钮 */
    @Override
    public void init() {
        if (view == View.DIAGRAM && menu.plan().diagram == null) {
            view = View.PREVIEW;
        }
        menu.showDiagram(view == View.DIAGRAM);
        super.init();
        int bookX = 182;
        if (menu.plan().table != null) {
            bookX = BOOK_X;
        } else if (view == View.TABLE) {
            view = View.PREVIEW;
        }
        addRenderableWidget(new BookButton(leftPos + bookX, topPos + 5));
        Button.Builder builder = Button.builder(ASSEMBLE, new Assemble());
        builder.bounds(leftPos + 161, topPos + 91, 44, 19);
        assemble = addRenderableWidget(builder.build());
        assemble.visible = view != View.DIAGRAM;
        if (menu.plan().diagram != null) {
            addDiagramButton();
        }
        assemble.active = assemble.visible && menu.canAssemble();
        if (menu.plan().table != null) {
            addTableButton();
        }
        if (view == View.TABLE) {
            page = Math.min(page, pageCount() - 1);
            if (pageCount() > 1) {
                addPageButton(-1, new TurnPage(-1), page > 0, null);
                addPageButton(1, new TurnPage(1), page + 1 < pageCount(), null);
            }
        } else if (view == View.PREVIEW) {
            addPreviewControls(leftPos + BenchStyle.PAD_X, topPos + BenchStyle.PAD_Y);
        }
    }

    /** 仅在客户端根据同步过来的槽位状态更新按钮 */
    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        assemble.active = assemble.visible && menu.canAssemble();
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        if (view == View.DIAGRAM) {
            return;
        }
        // 空槽里的图案是放料提示，鼠标悬停时告诉玩家缺少什么
        for (int index = 0; index <= menu.inputCount(); index = index + 1) {
            Slot slot = menu.getSlot(index);
            if (slot.hasItem() || !isHovering(slot.x, slot.y, 16, 16, mouseX, mouseY)) {
                continue;
            }
            Component hint = PREVIEW_HINT;
            if (index < menu.inputCount()) {
                ItemStack cost = menu.cost(index);
                hint = Component.translatable("sapphirelogic.bench.need", cost.getHoverName(), cost.getCount());
            }
            graphics.renderTooltip(font, hint, mouseX, mouseY);
        }
    }

    /** 用原版背景模糊和玩家当前资源包绘制面板 */
    @Override
    public void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {

        if (view == View.DIAGRAM) {
            BenchStyle.drawDiagram(graphics, font, menu.plan(), leftPos, topPos);
            return;
        }
        BenchStyle.drawPanel(graphics, menu, leftPos, topPos);
        if (menu.plan().table == null) {
            graphics.renderFakeItem(icon, leftPos + 8, topPos + 6);
        }
        if (view == View.TABLE && menu.plan().table != null) {
            SignalTableStyle.draw(graphics, font, menu.plan().table, page,
                    leftPos + BenchStyle.PAD_X, topPos + BenchStyle.PAD_Y);
        } else if (view == View.COSTS) {
            BenchStyle.drawCosts(graphics, font, menu, leftPos, topPos);
        } else {
            drawPreview(graphics, leftPos + BenchStyle.PAD_X, topPos + BenchStyle.PAD_Y);
        }
    }

    /** 原版调用这个方法时已经把坐标原点移到了面板左上角 */
    @Override
    public void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        if (menu.plan().table != null) {
            Component heading = BenchLabels.title(font, title);
            BenchStyle.label(graphics, font, heading, 60, 10, BenchLabels.TITLE_WIDTH, BenchStyle.INK);
        } else {
            graphics.drawString(font, title, 27, 10, BenchStyle.INK, false);
        }
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, BenchStyle.INK, false);
        if (view == View.DIAGRAM) {
            return;
        }
        BenchStyle.label(graphics, font, MATERIALS, 24, 29, 30, BenchStyle.INK);
        BenchStyle.label(graphics, font, RESULT, 183, 29, 39, BenchStyle.INK);
        Component product = BenchLabels.result(menu);
        BenchStyle.label(graphics, font, product, 183, 76, BenchLabels.RESULT_WIDTH, BenchStyle.INK);
        Component heading = previewTitle;
        if (menu.plan().diagram != null) {
            heading = Component.translatable("sapphirelogic.bench." + menu.plan().result);
        }
        int width = 72;
        if (view == View.COSTS) {
            heading = COSTS;
        } else if (view == View.TABLE && menu.plan().table != null) {
            heading = tableTitle();
            if (pageCount() == 1) {
                width = 102;
            }
        }
        BenchStyle.label(graphics, font, heading, 100, 29, width, BenchStyle.INK);
    }

    /** 右上角按钮只切换本地视图，装配后的成品也可以查看真值表 */
    private void addTableButton() {
        Component text = TABLE;
        Component hint = Component.translatable("sapphirelogic.bench.table_title", menu.preview().getHoverName());
        if (view == View.TABLE) {
            text = BACK;
            hint = Component.translatable("sapphirelogic.bench.back_hint");
        }
        Button.Builder builder = Button.builder(text, new ToggleTable());
        builder.bounds(leftPos + TABLE_X, topPos + 5, TABLE_WIDTH, 18);
        builder.tooltip(Tooltip.create(hint));
        addRenderableWidget(builder.build());
    }

    /** 只在带内部原理图的设备页使用顶部空位 */
    private void addDiagramButton() {
        Component label = Component.translatable("sapphirelogic.bench.diagram");
        if (view == View.DIAGRAM) {
            label = BACK;
        }
        Button.Builder builder = Button.builder(label, new ToggleDiagram());
        builder.bounds(leftPos + 103, topPos + 5, 56, 18);
        addRenderableWidget(builder.build());
    }

    /** 在端口示意和两级锁存图之间切换，不向服务端发送配方选择 */
    private final class ToggleDiagram implements Button.OnPress {
        /** 返回时恢复材料槽、成品槽和翻页键 */
        @Override
        public void onPress(Button button) {
            if (view == View.DIAGRAM) {
                view = View.PREVIEW;
            } else {
                view = View.DIAGRAM;
            }
            rebuildWidgets();
        }
    }

    /** 单页显示成品名，多页显示当前页码 */
    private Component tableTitle() {
        if (pageCount() > 1) {
            return Component.translatable("sapphirelogic.bench.table_page", page + 1, pageCount());
        }
        return Component.translatable("sapphirelogic.bench.table_title", BenchLabels.result(menu));
    }

    /** 用行数计算页数，最后不足四行的部分也单独显示 */
    private int pageCount() {
        int rows = menu.plan().table.rowCount();
        int limit = SignalTableStyle.ROWS_PER_PAGE;
        return Math.max(1, (rows + limit - 1) / limit);
    }

    /** 配方和真值表共用翻页按钮，具体翻页操作由各页面提供 */
    public void addPageButton(int step, Button.OnPress action, boolean enabled, Component disabledHint) {
        int offset = BenchStyle.NEXT_X;
        String arrow = ">";
        Component hint = Component.translatable("sapphirelogic.bench.next");
        if (step < 0) {
            offset = BenchStyle.PREVIOUS_X;
            arrow = "<";
            hint = Component.translatable("sapphirelogic.bench.previous");
        }
        if (!enabled && disabledHint != null) {
            hint = disabledHint;
        }
        Button.Builder builder = Button.builder(Component.literal(arrow), action);
        builder.bounds(leftPos + offset, topPos + 27, BenchStyle.ARROW_WIDTH, 13);
        builder.tooltip(Tooltip.create(hint));
        Button button = addRenderableWidget(builder.build());
        button.active = enabled;
    }

    /** 每次重新打开真值表都从第一行开始 */
    private final class ToggleTable implements Button.OnPress {
        /** 返回预览后恢复原来的拉杆和配方翻页按钮 */
        @Override
        public void onPress(Button button) {
            page = 0;
            if (view == View.TABLE) {
                view = View.PREVIEW;
            } else {
                view = View.TABLE;
            }
            rebuildWidgets();
        }
    }

    /** 控制多页转换表的位置 */
    private final class TurnPage implements Button.OnPress {
        private final int step;

        /** 负数向前，正数向后 */
        private TurnPage(int step) {
            this.step = step;
        }

        /** 翻页后重新检查前后两个按钮是否可用 */
        @Override
        public void onPress(Button button) {
            page = page + step;
            rebuildWidgets();
        }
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
        public void onPress() {
            if (view == View.COSTS) {
                view = View.PREVIEW;
            } else {
                view = View.COSTS;
            }
            rebuildWidgets();
        }

        /** 使用原版按钮和书本物品贴图 */
        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            // 早期版本的按钮会自动绘制文字，书本只需背景和图标
            setMessage(Component.empty());
            super.renderWidget(graphics, mouseX, mouseY, partialTick);
            setMessage(HINT);
            graphics.renderFakeItem(BOOK, getX() + 3, getY() + 1);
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
