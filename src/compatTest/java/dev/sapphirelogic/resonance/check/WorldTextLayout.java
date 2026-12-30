package dev.sapphirelogic.resonance.check;

import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.io.IOException;

/** 用玩家实际使用的字体检查所有告示牌和手记，包括本次没有抽中的战利品 */
final class WorldTextLayout {
    // 原版 BookViewScreen 只在这块区域里绘制正文
    private static final int PAGE_WIDTH = 114;
    private static final int PAGE_HEIGHT = 128;
    private final Font font;
    private final int signWidth;
    private int lines;
    private int pages;
    private int problems;

    /** 标牌宽度来自已放置的原版方块实体 */
    private WorldTextLayout(Font font, int signWidth) {
        this.font = font;
        this.signWidth = signWidth;
    }

    /** 合并读带机和谐振界的同名资源，防止只检查到第一份文件 */
    static void check(Minecraft game, int signWidth) throws IOException {
        String language = game.getLanguageManager().getSelected();
        var file = Identifier.fromNamespaceAndPath("sapphirelogic_resonance", "lang/" + language + ".json");
        var layout = new WorldTextLayout(game.font, signWidth);
        for (var resource : game.getResourceManager().getResourceStack(file)) {
            try (var reader = resource.openAsReader()) {
                var labels = JsonParser.parseReader(reader).getAsJsonObject();
                for (String key : labels.keySet()) {
                    layout.measure(key);
                }
            }
        }
        layout.report();
    }

    /** 标牌按单行宽度计算，书页还要考虑手动换行和按单词折行 */
    private void measure(String key) {
        Component label = Component.translatable(key);
        if (key.startsWith("sign.sapphirelogic.")) {
            lines = lines + 1;
            verify(key, font.width(label), signWidth);
        }
        if (key.startsWith("story.sapphirelogic.") && key.contains(".page.")) {
            pages = pages + 1;
            int rows = font.split(label, PAGE_WIDTH).size();
            verify(key, rows * font.lineHeight, PAGE_HEIGHT);
        }
    }

    /** 一轮输出所有放不下的语言键，便于集中修正 */
    private void verify(String key, int size, int limit) {
        if (size > limit) {
            problems = problems + 1;
            System.out.println("COMPAT OVERFLOW " + key + " size=" + size + " limit=" + limit);
        }
    }

    /** 避免资源路径错误时跳过全部检查 */
    private void report() {
        System.out.println("COMPAT TEXT signs=" + lines + " pages=" + pages + " problems=" + problems);
        if (lines == 0 || pages == 0 || problems != 0) {
            throw new IllegalStateException("告示牌或手记排版不合格");
        }
    }
}
