package dev.sapphirelogic.tools.workbench;

import net.minecraft.client.gui.Font;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;

/** 仅在装配台的窄栏使用短名称，背包、提示框和查看器保留完整物品名 */
final class BenchLabels {
    static final int TITLE_WIDTH = 62;
    static final int RESULT_WIDTH = 45;
    private static final String PREFIX = "sapphirelogic.bench.short.";
    private static final Component TITLE = Component.translatable(PREFIX + "title");

    /** 标题和切换按钮共用一行，放得下时优先显示原名 */
    static Component title(Font font, Component fullName) {
        if (font.width(fullName) <= TITLE_WIDTH) {
            return fullName;
        }
        return TITLE;
    }

    /** 新成品没有单独设置简称时，沿用物品名和原有的缩放规则 */
    static Component result(WorkbenchMenu menu) {
        String key = PREFIX + menu.plan().result;
        if (Language.getInstance().has(key)) {
            return Component.translatable(key);
        }
        return menu.preview().getHoverName();
    }
}
