package dev.sapphirelogic.content.machine;

import dev.sapphirelogic.tools.machine.ReaderPanel;
import dev.sapphirelogic.tools.machine.TapeCode;
import dev.sapphirelogic.tools.machine.Transport;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** 六个版本共用读带机操作，绘制和注册交给各自的界面 */
abstract class ReaderControls extends AbstractContainerScreen<ReaderMenu> {
    protected static final String PREFIX = "screen.sapphirelogic_resonance.";
    private final AbstractButton[] holes = new AbstractButton[TapeCode.LENGTH];
    private Button play;
    private Button step;
    private Button reset;
    private Button speed;

    /** 保持背包和槽位同步使用菜单内的坐标 */
    protected ReaderControls(ReaderMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, ReaderPanel.WIDTH, ReaderPanel.HEIGHT);
        inventoryLabelX = ReaderMenu.INVENTORY_X - 1;
        inventoryLabelY = ReaderMenu.INVENTORY_Y - 12;
    }

    /** 读头从左向右走，机器运行时暂停编辑 */
    @Override
    protected void init() {
        super.init();
        for (int position = 0; position < holes.length; position = position + 1) {
            holes[position] = addRenderableWidget(newHole(position));
        }
        play = control(8, 45, ReaderMenu.PLAY, "play");
        step = control(56, 42, ReaderMenu.STEP, "step");
        reset = control(101, 42, ReaderMenu.RESET, "reset");
        speed = control(146, 54, ReaderMenu.SPEED, "speed");
        speed.setTooltip(Tooltip.create(Component.translatable(PREFIX + "speed_hint")));
    }

    /** 按钮状态以服务端返回的菜单数据为准，其他玩家的改动也会在这里出现 */
    protected void refreshButtons() {
        boolean playing = menu.mode() == Transport.PLAYING;
        play.active = menu.ready();
        step.active = menu.ready();
        reset.active = menu.mode() != Transport.STOPPED;
        String action = "play";
        if (playing) {
            action = "stop";
        }
        play.setMessage(Component.translatable(PREFIX + action));
        speed.setMessage(Component.translatable(PREFIX + "speed", menu.period()));
        for (AbstractButton hole : holes) {
            hole.active = menu.loaded() && !playing;
        }
    }

    /** 每拍一个打孔键，按钮接口随游戏版本变化 */
    protected abstract AbstractButton newHole(int position);

    /** 空白纸、停机和播放分别给出对应的操作信息 */
    protected Component status() {
        if (!menu.loaded()) {
            return Component.translatable(PREFIX + "empty");
        }
        if (!menu.ready()) {
            return Component.translatable(PREFIX + "punch");
        }
        if (menu.mode() == Transport.STOPPED) {
            return Component.translatable(PREFIX + "idle");
        }
        int bit = 0;
        if (TapeCode.high(menu.code(), menu.head())) {
            bit = 1;
        }
        return Component.translatable(PREFIX + "output", menu.head() + 1, bit);
    }

    /** 下排按钮沿用原版样式和键盘交互 */
    private Button control(int x, int width, int action, String label) {
        Button.Builder<?> builder = Button.builder(Component.translatable(PREFIX + label), new Control(action));
        builder.bounds(leftPos + x, topPos + 73, width, 19);
        return addRenderableWidget(builder.build());
    }

    /** 不在客户端直接编辑物品，只发送菜单按钮编号 */
    protected void send(int action) {
        if (minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, action);
        }
    }

    /** 播放、单步、复位和变速共用同一种按钮处理 */
    private final class Control implements Button.OnPress {
        private final int action;

        /** 记住这个控件负责的指令 */
        private Control(int action) {
            this.action = action;
        }

        /** 交由服务端校验 */
        @Override
        public void onPress(Button button) {
            send(action);
        }
    }

}
