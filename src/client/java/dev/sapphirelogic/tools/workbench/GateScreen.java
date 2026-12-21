package dev.sapphirelogic.tools.workbench;

import dev.sapphirelogic.tools.logic.GatePlan;
import dev.sapphirelogic.tools.logic.GatePrograms;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** A、B、Y 三个拉杆选择双输入门，非门单独测试反相效果 */
public final class GateScreen extends WorkbenchScreen {
    private static final Component HEADING = Component.translatable("sapphirelogic.bench.preview");
    private static final Component LOCKED = Component.translatable("sapphirelogic.bench.locked");
    private static final int OUTPUT = 2;
    private static final int FIRST_DEVICE = GatePrograms.INVERTER + 1;
    private int lastGate = GatePrograms.DEFAULT;
    private int requested = GatePrograms.DEFAULT;
    private boolean inverterInput;
    private int displayed = -1;
    private boolean editable;

    /** 每次打开菜单时创建独立的输入开关 */
    public GateScreen(WorkbenchMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, menu.cost(menu.inputCount() - 1), HEADING);
    }

    /** 配方或成品槽变化后，按服务器同步的结果刷新按钮 */
    @Override
    protected void containerTick() {
        super.containerTick();
        if (!menu.canSelect() && !single() && menu.plan() instanceof GatePlan) {
            requested = menu.selection();
        }
        if (displayed != menu.selection() || editable != menu.canSelect()) {
            displayed = menu.selection();
            editable = menu.canSelect();
            rebuildWidgets();
        }
    }

    /** 非门单独使用一进一出的布局，两个模式都有输出拉杆 */
    @Override
    protected void addPreviewControls(int left, int top) {
        if (!(menu.plan() instanceof GatePlan)) {
            addPages();
            return;
        }
        Component label = Component.translatable("sapphirelogic.bench.to_not");
        if (single()) {
            label = Component.translatable("sapphirelogic.bench.to_double");
        }
        Button.Builder<?> builder = Button.builder(label, new ChangeMode());
        builder.bounds(leftPos + 114, topPos + 5, 65, 18);
        if (!menu.canSelect()) {
            builder.tooltip(LOCKED);
        }
        Button mode = addRenderableWidget(builder.build());
        mode.active = menu.canSelect();
        if (single()) {
            addRenderableWidget(new SwitchButton(0, left + GateStyle.INPUT_LEFT, top + GateStyle.CENTER));
        } else {
            addRenderableWidget(new SwitchButton(0, left + GateStyle.INPUT_LEFT, top + GateStyle.UPPER));
            addRenderableWidget(new SwitchButton(1, left + GateStyle.INPUT_LEFT, top + GateStyle.LOWER));
        }
        addRenderableWidget(new SwitchButton(OUTPUT, left + GateStyle.OUTPUT_LEFT, top + GateStyle.CENTER));
        addPages();
    }

    /** 双输入显示选门编码，非门显示反相前后的信号 */
    @Override
    protected void drawPreview(GuiGraphicsExtractor graphics, int left, int top) {
        if (!(menu.plan() instanceof GatePlan)) {
            BenchStyle.drawDevice(graphics, font, menu, left, top);
            return;
        }
        GatePlan plan = (GatePlan) menu.plan();
        GateStyle.drawCircuit(graphics, font, plan, left, top, positions());
    }

    /** 判断是否正在使用非门底板 */
    private boolean single() {
        return menu.selection() == GatePrograms.INVERTER;
    }

    /** 拉杆和成品都按服务端确认的编码显示 */
    private boolean[] positions() {
        if (single()) {
            return new boolean[]{inverterInput, false, !inverterInput};
        }
        return GatePrograms.positions(menu.selection());
    }

    /** 发送配方编号，由服务器检查选择范围和成品槽 */
    private void select(int program) {
        if (menu.canSelect() && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, WorkbenchMenu.SELECT + program);
        }
    }

    /** 箭头放在标题两侧，不占用原有的拉杆位置 */
    private void addPages() {
        if (menu.planCount() > FIRST_DEVICE) {
            arrow(46, "<", -1, "previous");
            arrow(138, ">", 1, "next");
        }
    }

    /** 成品未取走时暂停翻页，避免更换成品名称 */
    private void arrow(int offset, String sign, int step, String key) {
        Button.Builder<?> builder = Button.builder(Component.literal(sign), new ChangePage(step));
        builder.bounds(leftPos + offset, topPos + 27, 16, 13);
        Component hint = Component.translatable("sapphirelogic.bench." + key);
        if (!menu.canSelect()) {
            hint = LOCKED;
        }
        builder.tooltip(hint);
        Button arrow = addRenderableWidget(builder.build());
        arrow.active = menu.canSelect();
    }

    /** 所有逻辑门共用第一页，额外配方自动排到后面 */
    private final class ChangePage implements Button.OnPress {
        private final int step;

        /** 正数向后翻，负数向前翻 */
        private ChangePage(int step) {
            this.step = step;
        }

        /** 首尾相接，返回选门页时恢复之前的开关组合 */
        @Override
        public void onPress(Button button) {
            int next = menu.selection() + step;
            if (menu.plan() instanceof GatePlan) {
                lastGate = menu.selection();
                next = FIRST_DEVICE;
                if (step < 0) {
                    next = menu.planCount() - 1;
                }
            } else if (next < FIRST_DEVICE || next >= menu.planCount()) {
                next = lastGate;
            }
            select(next);
        }
    }

    /** 切换非门时保留上一次双输入编码 */
    private final class ChangeMode implements Button.OnPress {
        /** 点击标题栏按钮切换底板 */
        @Override
        public void onPress(Button button) {
            if (single()) {
                select(requested);
            } else {
                select(GatePrograms.INVERTER);
            }
        }
    }

    /** 与原版按钮共用鼠标、键盘和读屏处理 */
    private final class SwitchButton extends AbstractButton {
        private final int index;
        private boolean previous;

        /** 三个按钮依次对应 A、B、Y，成品未取走时锁定选门编码 */
        private SwitchButton(int index, int x, int centerY) {
            super(x, centerY - GateStyle.SWITCH_HEIGHT / 2, 19, GateStyle.SWITCH_HEIGHT, Component.empty());
            this.index = index;
            active = single() || menu.canSelect();
            refreshLabel();
        }

        /** 提示当前引脚、数值和操作方式 */
        private void refreshLabel() {
            previous = positions()[index];
            Component bit = GateStyle.bit(previous);
            Component label;
            if (!active) {
                label = LOCKED;
            } else if (single()) {
                label = Component.translatable("sapphirelogic.bench.invert", bit);
                if (index != OUTPUT) {
                    label = Component.translatable("sapphirelogic.bench.input", "A", bit);
                }
            } else if (index == OUTPUT) {
                label = Component.translatable("sapphirelogic.bench.output", bit);
            } else {
                String name = "A";
                if (index == 1) {
                    name = "B";
                }
                label = Component.translatable("sapphirelogic.bench.selector", name, bit);
            }
            setMessage(label);
            setTooltip(Tooltip.create(label));
        }

        /** 连续快速拨动时按上次请求接着修改，避免等待服务器期间丢掉前一次操作 */
        @Override
        public void onPress(InputWithModifiers input) {
            if (single()) {
                inverterInput = !inverterInput;
            } else if (menu.canSelect()) {
                requested = GatePrograms.toggle(requested, index);
                select(requested);
            }
        }

        /** 拉杆状态改变时同步刷新操作提示 */
        @Override
        protected void extractContents(GuiGraphicsExtractor graphics) {
            if (previous != positions()[index]) {
                refreshLabel();
            }
            GateStyle.drawSwitch(graphics, getX(), getY(), previous, isHighlighted());
        }

        /** 使用原版按钮的读屏提示 */
        @Override
        public void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }
}
