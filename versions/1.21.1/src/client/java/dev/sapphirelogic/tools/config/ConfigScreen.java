package dev.sapphirelogic.tools.config;

import com.google.gson.JsonObject;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.List;

/** 原版控件组成的配置页，取消和按 Esc 都会丢弃草稿 */
public final class ConfigScreen extends Screen {
    private static final Logger LOGGER = LoggerFactory.getLogger("sapphirelogic");
    private final Screen parent;
    private final ClientPreferences preferences;
    private final List<TooltipFeature> features;
    private final JsonObject draft;
    private int left;
    private int top;
    private int page;
    private boolean saveFailed;

    /** 记住返回页面，复制当前设置，避免未保存的改动立即生效 */
    public ConfigScreen(Screen parent, ClientPreferences preferences) {
        super(Component.translatable("sapphirelogic.config.title"));
        this.parent = parent;
        this.preferences = preferences;
        this.features = preferences.features();
        this.draft = preferences.draft();
    }

    /** 【接口固定】根据当前窗口尺寸创建开关，窗口变化时保留草稿 */
    @Override
    protected void init() {
        left = (width - ConfigStyle.WIDTH) / 2;
        top = (height - ConfigStyle.HEIGHT) / 2;
        int first = page * ConfigStyle.ROWS;
        int end = Math.min(features.size(), first + ConfigStyle.ROWS);
        for (int index = first; index < end; index = index + 1) {
            TooltipFeature feature = features.get(index);
            int rowY = top + ConfigStyle.TOP + (index - first) * ConfigStyle.ROW_HEIGHT;
            Toggle toggle = new Toggle(feature);
            Button button = addButton(toggle.label(), ConfigStyle.SWITCH_X, rowY + 5,
                    ConfigStyle.SWITCH_WIDTH, toggle);
            button.setTooltip(net.minecraft.client.gui.components.Tooltip.create(toggle.description()));
        }
        if (features.size() > ConfigStyle.ROWS) {
            Button back = addButton(Component.literal("<"), 242, top + 11, 22, new TurnPage(-1));
            Button next = addButton(Component.literal(">"), 270, top + 11, 22, new TurnPage(1));
            back.active = page > 0;
            next.active = end < features.size();
        }
        int footer = top + ConfigStyle.FOOTER;
        addButton(Component.translatable("sapphirelogic.config.reset"), 12, footer, 92, new Reset());
        addButton(CommonComponents.GUI_CANCEL, 112, footer, 84, new Cancel());
        addButton(Component.translatable("sapphirelogic.config.save"), 204, footer, 88, new Save());
    }

    /** 【接口固定】先画面板和文字，再由原版绘制可点击的按钮 */
    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        ConfigStyle.panel(graphics, font, left, top, title);
        int first = page * ConfigStyle.ROWS;
        int end = Math.min(features.size(), first + ConfigStyle.ROWS);
        for (int index = first; index < end; index = index + 1) {
            int rowY = top + ConfigStyle.TOP + (index - first) * ConfigStyle.ROW_HEIGHT;
            String key = features.get(index).key();
            ConfigStyle.row(graphics, font, left, rowY, key, draft.get(key).getAsBoolean());
        }
        if (saveFailed) {
            Component message = Component.translatable("sapphirelogic.config.error");
            graphics.drawCenteredString(font, message, width / 2, top + ConfigStyle.HEIGHT + 2, ConfigStyle.ERROR);
        }
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    /** 返回进入设置前的页面，按 Esc 不会写入文件 */
    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    /** 创建原版按钮，横向位置从面板左边开始计算 */
    private Button addButton(Component label, int offset, int rowY, int buttonWidth, Button.OnPress action) {
        Button.Builder builder = Button.builder(label, action);
        builder.bounds(left + offset, rowY, buttonWidth, Button.DEFAULT_HEIGHT);
        Button button = builder.build();
        return addRenderableWidget(button);
    }

    /** 每个开关只操作自己对应的功能 */
    private final class Toggle implements Button.OnPress {
        private final TooltipFeature feature;

        /** 绑定一个配置项 */
        private Toggle(TooltipFeature feature) {
            this.feature = feature;
        }

        /** 生成带状态文字的按钮，颜色只作为辅助 */
        private Component label() {
            if (draft.get(feature.key()).getAsBoolean()) {
                return Component.translatable("options.on").withStyle(ChatFormatting.GREEN);
            }
            return Component.translatable("options.off");
        }

        /** 悬停或键盘聚焦时显示完整名称和说明 */
        private Component description() {
            String key = "sapphirelogic.config." + feature.key();
            MutableComponent text = Component.translatable(key);
            text.append("\n");
            text.append(Component.translatable(key + ".hint"));
            return text;
        }

        /** 切换当前草稿里的开关，更新按钮文字 */
        @Override
        public void onPress(Button button) {
            boolean enabled = draft.get(feature.key()).getAsBoolean();
            draft.addProperty(feature.key(), !enabled);
            button.setMessage(label());
        }
    }

    /** 选项超过一页后，自动启用翻页按钮 */
    private final class TurnPage implements Button.OnPress {
        private final int step;

        /** 保存本次翻页方向 */
        private TurnPage(int step) {
            this.step = step;
        }

        /** 保留所有页面的设置，只重建当前页的控件 */
        @Override
        public void onPress(Button button) {
            page = page + step;
            rebuildWidgets();
        }
    }

    /** 恢复所有选项的初始值，仍需点击保存才能生效 */
    private final class Reset implements Button.OnPress {
        /** 读取各功能自己的默认值 */
        @Override
        public void onPress(Button button) {
            for (TooltipFeature feature : features) {
                draft.addProperty(feature.key(), feature.defaultEnabled());
            }
            rebuildWidgets();
        }
    }

    /** 放弃草稿 */
    private final class Cancel implements Button.OnPress {
        /** 与按 Esc 一样返回上一级 */
        @Override
        public void onPress(Button button) {
            onClose();
        }
    }

    /** 保存时才更新当前客户端使用的设置 */
    private final class Save implements Button.OnPress {
        /** 写入失败时保留草稿和页面，允许再次保存 */
        @Override
        public void onPress(Button button) {
            try {
                preferences.save(draft);
                onClose();
            } catch (IOException error) {
                saveFailed = true;
                LOGGER.error("保存配置失败", error);
            }
        }
    }
}
